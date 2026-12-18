#version 120

#define VSH

#include "/libs/rple.glsl"
#include "/libs/fog.glsl"
#include "/libs/lighting.glsl"

varying vec2 texcoord;
varying vec4 glcolor;

void main() {
    setLightMapCoordinates();

    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    gl_Position = ftransform();
    setFogCoordinate();
    glcolor = diffuseLight(gl_Color);
}