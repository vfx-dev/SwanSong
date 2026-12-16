#version 120

uniform int fogMode;

varying vec4 glcolor;

void main() {
    vec4 color = glcolor;
    if (fogMode == 9729) {
        color.rgb = mix(color.rgb, gl_Fog.color.rgb, clamp((gl_FogFragCoord - gl_Fog.start) * gl_Fog.scale, 0.0, 1.0));
    } else if (fogMode == 2048) {
        color.rgb = mix(color.rgb, gl_Fog.color.rgb, 1.0 - clamp(exp(-gl_Fog.density * gl_FogFragCoord), 0.0, 1.0));
    }

/* DRAWBUFFERS:0 */
    gl_FragData[0] = color; //gcolor
}
