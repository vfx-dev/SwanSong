#version 120

#define VSH

#include "/libs/rple.glsl"
#include "/libs/fog.glsl"

varying vec4 glcolor;

void main() {
    setLightMapCoordinates();

    gl_Position = ftransform();
    setFogCoordinate();
    glcolor = gl_Color;
}