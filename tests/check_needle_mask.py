"""Check caption and needle separation after moving captions below the physical dial."""
from pathlib import Path
import re
root=Path("src/cn/rickystudio/classbell")
clock=(root/"ClockFace.java").read_text(encoding="utf8")
chart=(root/"UsageChart.java").read_text(encoding="utf8")
geom=(root/"DialGeometry.java").read_text(encoding="utf8")
def number(key):
    return float(re.search(rf"{key}=([0-9.]+)f",geom).group(1))
heading=number("CHART_HEADING_Y")
value=number("CHART_VALUE_Y")
offset=number("CLOCK_CAPTION_OFFSET")
ratio=number("CAPTION_HEIGHT_RATIO")
assert heading-364==heading+offset-369
assert value-heading==46
assert number("CLOCK_VALUE_SIZE")==40 and number("VALUE_SIZE")==36
assert "setTextSize(DialGeometry.CLOCK_VALUE_SIZE)" in clock
assert heading+offset-number("HEADING_SIZE")>369
assert value+offset<400*ratio
assert "c.rotate(angle,200,195)" in clock and "c.drawLine(200,196,200,49,p)" in clock
assert "DialGeometry.CHART_HEADING_Y+DialGeometry.CLOCK_CAPTION_OFFSET" in clock
assert "DialGeometry.CHART_VALUE_Y+DialGeometry.CLOCK_CAPTION_OFFSET" in clock
assert "DialGeometry.CHART_HEADING_Y" in chart and "DialGeometry.CHART_VALUE_Y" in chart
assert "saveLayer(30,30,370,360" not in clock
print("Caption geometry: equal optical disk-edge spacing, shared baseline interval, unchanged needle path, no overlap or mask layer.")
