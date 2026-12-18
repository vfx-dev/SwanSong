#version 120

#define FSH

#include "/libs/fog.glsl"

uniform sampler2D texture;

varying vec2 texcoord;
varying vec4 glcolor;

void main() {
    vec4 color = texture2D(texture, texcoord) * glcolor;

/* DRAWBUFFERS:0 */
    gl_FragData[0] = applyFog(color); //gcolor
}