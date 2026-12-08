#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 localPoint;
flat out vec2 halfSize;
flat out vec4 material;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    localPoint = UV0;
    halfSize = vec2(UV2) * 0.125;
    material = Color;
}
