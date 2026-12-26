"""The name of the fishing game for pictures, read from core-api FishingGame.java, the only place where it is written."""
import pathlib
import re

SOURCE = pathlib.Path(__file__).resolve().parent.parent / "core-api/src/main/java/pl/mchosting/server/api/FishingGame.java"


def _constant(name):
    return re.search(rf'String {name} = "([^"]+)"', SOURCE.read_text(encoding="utf-8")).group(1)


FISHING = _constant("NAME")
FISHING_SHORT = _constant("SHORT_NAME")
