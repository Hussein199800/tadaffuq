# رسوم بطاقات الرئيسية (متجهات خفيفة، أقل من 3 ك.ب للواحد). شغّل: python3 tools/art.py app/src/main/res/drawable [preview.html]
# كل شكل: (مسار، تعبئة) والتعبئة لون أو (x1,y1,x2,y2,لون1,لون2)
import sys


def rr(x, y, w, h, r):
    return (f"M{x+r},{y}h{w-2*r}a{r},{r} 0 0 1 {r},{r}v{h-2*r}a{r},{r} 0 0 1 {-r},{r}"
            f"h{-(w-2*r)}a{r},{r} 0 0 1 {-r},{-r}v{-(h-2*r)}a{r},{r} 0 0 1 {r},{-r}z")


def ci(cx, cy, r):
    return f"M{cx-r},{cy}a{r},{r} 0 1 0 {2*r},0a{r},{r} 0 1 0 {-2*r},0z"


def v(y1, y2, a, b):
    return (0, y1, 0, y2, a, b)


W = "#FFFFFFFF"
SHADOW = "#1F0B1B33"
ground = lambda cx=32, rx=20: (f"M{cx-rx},58a{rx},3 0 1 0 {2*rx},0a{rx},3 0 1 0 {-2*rx},0z", SHADOW)

ART = {
    # كرة أرضية بمؤشر
    "browser": [
        ground(),
        (ci(30, 31, 23), (10, 8, 50, 54, "#FF9A7BFF", "#FF5B3FC4")),
        ("M30,8c-7,5 -11,14 -11,23s4,18 11,23c7,-5 11,-14 11,-23s-4,-18 -11,-23zM30,12c5,5 7.6,12 7.6,19s-2.6,14 -7.6,19c-5,-5 -7.6,-12 -7.6,-19s2.6,-14 7.6,-19z", "#73FFFFFF"),
        ("M9,22.5h42l1.2,3h-44.4zM7.8,36.5h44.4l-1.2,3h-42z", "#73FFFFFF"),
        (ci(22, 19, 6), "#40FFFFFF"),
        ("M37,32l20,8.4c1.4,0.6 1.3,2.6 -0.2,3l-7.4,2.2l-3.4,7c-0.7,1.4 -2.7,1.2 -3.1,-0.3l-7.3,-18.6c-0.4,-1.1 0.4,-2.1 1.4,-1.7z", (36, 32, 54, 54, "#FFFFD36B", "#FFF08A1D")),
    ],
    # مغناطيس
    "torrent": [
        ground(),
        ("M10,12h13v21a9,9 0 0 0 18,0v-21h13v21a22,22 0 0 1 -44,0z", (10, 10, 54, 56, "#FFFF7A70", "#FFC92A3E")),
        ("M10,12h13v10h-13zM41,12h13v10h-13z", v(12, 22, "#FFFFFFFF", "#FFCBD5E1")),
        ("M14,26h3.5v8a14,14 0 0 0 7,12.2c-6,-1.4 -10.5,-6.5 -10.5,-12.6z", "#59FFFFFF"),
        ("M30.2,8h3.6v9.5h4.4l-6.2,7l-6.2,-7h4.4z", v(8, 25, "#FF43D6A6", "#FF0B7F63")),
    ],
    # أوراق روابط مكدّسة وحلقتا سلسلة
    "links": [
        ground(),
        (rr(16, 7, 34, 42, 6), v(7, 49, "#FFBFE3D6", "#FF8CCDB8")),
        (rr(10, 12, 34, 43, 6), v(12, 55, "#FFFFFFFF", "#FFE3F3EC")),
        (rr(16, 20, 22, 3.6, 1.8), "#FF7CC7B0"), (rr(16, 28, 17, 3.6, 1.8), "#FFB5DFD1"), (rr(16, 36, 11, 3.6, 1.8), "#FFB5DFD1"),
        (ci(46, 43, 13), (34, 30, 58, 56, "#FF36C79B", "#FF0B7F63")),
        ("M44.4,35h3.2v7.8l3,-3l2.3,2.3l-6.9,6.9l-6.9,-6.9l2.3,-2.3l3,3z", W),
    ],
    # درع بقفل
    "vault": [
        ground(),
        ("M32,5l22,7.6v16.4c0,14 -9,23.6 -22,28c-13,-4.4 -22,-14 -22,-28v-16.4z", (10, 6, 54, 58, "#FFFF9D7A", "#FFB3401E")),
        ("M32,5l22,7.6v16.4c0,14 -9,23.6 -22,28z", "#1F000000"),
        ("M25,28v-4.6a7,7 0 0 1 14,0v4.6h-3.6v-4.6a3.4,3.4 0 0 0 -6.8,0v4.6z", W),
        (rr(21, 27, 22, 17, 4.5), v(27, 44, "#FFFFE08A", "#FFF2A41F")),
        ("M32,31.4a2.7,2.7 0 0 1 1.5,5v3.4h-3v-3.4a2.7,2.7 0 0 1 1.5,-5z", "#FF7A3A00"),
    ],
    # أعمدة وخط صاعد
    "reports": [
        ground(),
        (rr(8, 9, 48, 46, 8), v(9, 55, "#FFFFFFFF", "#FFDCE9FA")),
        (rr(15, 35, 8, 14, 2.6), v(35, 49, "#FF9CC7FF", "#FF5C9BEA")),
        (rr(28, 28, 8, 21, 2.6), v(28, 49, "#FF5C9BEA", "#FF2F6FCB")),
        (rr(41, 21, 8, 28, 2.6), v(21, 49, "#FF2F6FCB", "#FF174B86")),
        ("M15.4,28.4l12,-9.2l5.4,3.6l10.6,-8.4l2.2,2.8l-12.7,10l-5.4,-3.6l-9.9,7.6z", (15, 28, 46, 14, "#FFFFC45C", "#FFF08A1D")),
        (ci(44.6, 15.8, 3.4), "#FFF08A1D"),
    ],
    # سلة
    "trash": [
        ground(),
        ("M14,20h36l-3.2,31.6a6,6 0 0 1 -6,5.4h-17.6a6,6 0 0 1 -6,-5.4z", (14, 20, 50, 56, "#FFFFCF7D", "#FFE0901E")),
        ("M23.4,27h3.4l1.4,22h-3.4zM30.4,27h3.2v22h-3.2zM37.2,27h3.4l-1.4,22h-3.4z", "#8CFFFFFF"),
        (rr(10, 12, 44, 8.5, 4.2), v(12, 21, "#FFF7B955", "#FFC77410")),
        ("M25,12v-2.4a3.6,3.6 0 0 1 3.6,-3.6h6.8a3.6,3.6 0 0 1 3.6,3.6v2.4h-3.4v-2.4h-7.2v2.4z", "#FFC77410"),
    ],
}


def vector(shapes):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"',
           '    android:width="64dp" android:height="64dp" android:viewportWidth="64" android:viewportHeight="64">']
    for d, f in shapes:
        if isinstance(f, str):
            out.append(f'    <path android:pathData="{d}" android:fillColor="{f}" android:fillType="evenOdd" />')
        else:
            x1, y1, x2, y2, a, b = f
            out += [f'    <path android:pathData="{d}" android:fillType="evenOdd">', '        <aapt:attr name="android:fillColor">',
                    f'            <gradient android:type="linear" android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}" android:startColor="{a}" android:endColor="{b}" />',
                    '        </aapt:attr>', '    </path>']
    return "\n".join(out + ["</vector>", ""])


def svg(name, shapes):
    css = lambda c: "#" + c[3:] + c[1:3]
    s = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="128" height="128">'
    for i, (d, f) in enumerate(shapes):
        fill = f if isinstance(f, str) else None
        if fill is None:
            x1, y1, x2, y2, a, b = f
            s += f'<linearGradient id="{name}{i}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}"><stop stop-color="{css(a)}"/><stop offset="1" stop-color="{css(b)}"/></linearGradient>'
        s += f'<path fill-rule="evenodd" d="{d}" fill="{css(fill) if fill else f"url(#{name}{i})"}"/>'
    return s + "</svg>"


for name, shapes in ART.items():
    open(f"{sys.argv[1]}/art_{name}.xml", "w").write(vector(shapes))
if len(sys.argv) > 2:
    bg = {"browser": "#E9E3FF", "torrent": "#FFE3E3", "links": "#DDF5EC", "vault": "#FFE9DF", "reports": "#E0EDFF", "trash": "#FFF0D6"}
    open(sys.argv[2], "w").write("<body style='display:flex;flex-wrap:wrap;gap:12px;width:460px;margin:12px'>" + "".join(
        f"<div style='background:{bg[n]};border-radius:18px;padding:4px'>{svg(n, s)}</div>" for n, s in ART.items()))
print(len(ART))
