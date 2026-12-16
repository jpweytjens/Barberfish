# /// script
# requires-python = ">=3.11"
# dependencies = ["fitdecode", "fit-tool", "loguru"]
# ///
"""Cut a ride recording down to one stretch of road, as a replayable FIT and a matching route.

The route is the stretch itself, so the map draws only that road: no grey lines from skimming
a longer route, and no reroute when the replay leaves it. A short recording also plays from its
start, where seeking through a long one breaks route tracking.

    uv run scripts/fixtures/trim_fit.py SRC.fit OUT_STEM "Route name" --km 6.0 8.5
    uv run scripts/fixtures/trim_fit.py SRC.fit OUT_STEM "Route name" --seconds 1200 1500

writes OUT_STEM.fit and OUT_STEM.gpx. `--km` counts the recording's own distance from its start;
`--seconds` counts time from its first record.
"""

import argparse
from pathlib import Path

import fitdecode
from fit_tool.fit_file_builder import FitFileBuilder
from fit_tool.profile.messages.event_message import EventMessage
from fit_tool.profile.messages.file_id_message import FileIdMessage
from fit_tool.profile.messages.record_message import RecordMessage
from fit_tool.profile.profile_type import Event, EventType, FileType, Manufacturer
from loguru import logger

SEMICIRCLE_DEGREES = 180 / 2**31
FIELDS = (
    "timestamp",
    "position_lat",
    "position_long",
    "enhanced_altitude",
    "enhanced_speed",
    "heart_rate",
    "cadence",
    "power",
    "distance",
)


def read_records(src: Path) -> list[dict]:
    with fitdecode.FitReader(src) as reader:
        return [
            {key: frame.get_value(key, fallback=None) for key in FIELDS}
            for frame in reader
            if isinstance(frame, fitdecode.FitDataMessage)
            and frame.name == "record"
            and frame.get_value("position_lat", fallback=None) is not None
        ]


def select(records: list[dict], by: str, start: float, end: float) -> list[dict]:
    if by == "km":
        return [
            r
            for r in records
            if r["distance"] is not None and start * 1000 <= r["distance"] <= end * 1000
        ]
    t0 = records[0]["timestamp"]
    return [r for r in records if start <= (r["timestamp"] - t0).total_seconds() <= end]


def epoch_ms(record: dict) -> int:
    return round(record["timestamp"].timestamp() * 1000)


def write_fit(records: list[dict], out: Path) -> None:
    builder = FitFileBuilder(auto_define=True, min_string_size=50)
    file_id = FileIdMessage()
    file_id.type = FileType.ACTIVITY
    file_id.manufacturer = Manufacturer.DEVELOPMENT.value
    file_id.product = 0
    file_id.time_created = epoch_ms(records[0])
    file_id.serial_number = 0x12345678
    builder.add(file_id)
    builder.add(timer_event(records[0], EventType.START))
    d0 = records[0]["distance"]
    for r in records:
        message = RecordMessage()
        message.timestamp = epoch_ms(r)
        message.position_lat = r["position_lat"] * SEMICIRCLE_DEGREES
        message.position_long = r["position_long"] * SEMICIRCLE_DEGREES
        if r["enhanced_altitude"] is not None:
            message.altitude = r["enhanced_altitude"]
        if r["enhanced_speed"] is not None:
            message.speed = r["enhanced_speed"]
        if r["distance"] is not None:
            message.distance = r["distance"] - d0
        for key in ("heart_rate", "cadence", "power"):
            if r[key] is not None:
                setattr(message, key, r[key])
        builder.add(message)
    builder.add(timer_event(records[-1], EventType.STOP_ALL))
    builder.build().to_file(str(out))


def timer_event(record: dict, kind: EventType) -> EventMessage:
    event = EventMessage()
    event.event = Event.TIMER
    event.event_type = kind
    event.timestamp = epoch_ms(record)
    return event


def write_gpx(records: list[dict], name: str, out: Path) -> None:
    points = "".join(
        f'<trkpt lat="{r["position_lat"] * SEMICIRCLE_DEGREES:.7f}" lon="{r["position_long"] * SEMICIRCLE_DEGREES:.7f}">'
        f"<ele>{r['enhanced_altitude']:.1f}</ele></trkpt>\n"
        for r in records
    )
    out.write_text(
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        '<gpx version="1.1" creator="barberfish-capture" xmlns="http://www.topografix.com/GPX/1/1">\n'
        f"<trk><name>{name}</name><trkseg>\n{points}</trkseg></trk>\n</gpx>\n"
    )


def main() -> None:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    parser.add_argument("src", type=Path)
    parser.add_argument("out_stem", type=Path)
    parser.add_argument("name", help="route name, as the Karoo will list it")
    span = parser.add_mutually_exclusive_group(required=True)
    span.add_argument("--km", nargs=2, type=float, metavar=("START", "END"))
    span.add_argument("--seconds", nargs=2, type=float, metavar=("START", "END"))
    args = parser.parse_args()

    by, (start, end) = ("km", args.km) if args.km else ("seconds", args.seconds)
    records = select(read_records(args.src), by, start, end)
    if not records:
        raise SystemExit(f"no records between {start} and {end} {by}")
    write_fit(records, args.out_stem.with_suffix(".fit"))
    write_gpx(records, args.name, args.out_stem.with_suffix(".gpx"))
    climb = records[-1]["enhanced_altitude"] - records[0]["enhanced_altitude"]
    logger.info(
        f"{args.out_stem.name}: {len(records)} records, "
        f"{(records[-1]['distance'] - records[0]['distance']) / 1000:.2f} km, "
        f"{records[0]['enhanced_altitude']:.0f} m to {records[-1]['enhanced_altitude']:.0f} m ({climb:+.0f} m), "
        f"{records[0]['timestamp']:%H:%M:%S} to {records[-1]['timestamp']:%H:%M:%S}"
    )


if __name__ == "__main__":
    main()
