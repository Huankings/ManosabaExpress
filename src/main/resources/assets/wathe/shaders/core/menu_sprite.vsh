#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 uv;
out vec4 tint;
out vec2 screenPoint;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // 从当前 GUI 投影还原左上原点的屏幕比例，兼容非整数窗口比例与模组渲染目标。
    screenPoint = gl_Position.xy / gl_Position.w * vec2(0.5, -0.5) + 0.5;
    uv = UV0;
    tint = Color;
}
