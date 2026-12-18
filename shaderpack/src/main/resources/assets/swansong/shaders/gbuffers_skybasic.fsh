#version 120

#define FSH

#include "/libs/fog.glsl"

varying vec4 glcolor;

void main() {
    vec4 color = glcolor;
/* DRAWBUFFERS:0 */
    gl_FragData[0] = applyFog(color); //gcolor
}
