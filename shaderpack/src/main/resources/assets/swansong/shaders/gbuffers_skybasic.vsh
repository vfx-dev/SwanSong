#version 120

#define VSH

#include "/libs/fog.glsl"

varying vec4 glcolor;

void main() {
    gl_Position = ftransform();
    setFogCoordinate();
    glcolor = gl_Color;
}
