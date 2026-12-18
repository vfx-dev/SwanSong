#version 120

#define VSH

#include "/libs/fog.glsl"

varying vec2 texcoord;
varying vec4 glcolor;

void main() {
    gl_Position = ftransform();
    setFogCoordinate();
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
}