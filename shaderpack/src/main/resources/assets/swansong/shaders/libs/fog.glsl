#ifdef VSH

void setFogCoordinate() {
    gl_FogFragCoord = length((gl_ModelViewMatrix * gl_Vertex).xyz);
}

#endif

#ifdef FSH

uniform int fogMode;

vec4 applyFog(vec4 color) {
    if (fogMode == 9729) {
        color.rgb = mix(color.rgb, gl_Fog.color.rgb, clamp((gl_FogFragCoord - gl_Fog.start) * gl_Fog.scale, 0.0, 1.0));
    } else if (fogMode == 2048) {
        color.rgb = mix(color.rgb, gl_Fog.color.rgb, 1.0 - clamp(exp(-gl_Fog.density * gl_FogFragCoord), 0.0, 1.0));
    } else if (fogMode == 2049) {
        float depth = gl_Fog.density * gl_FogFragCoord;
        color.rgb = mix(color.rgb, gl_Fog.color.rgb, 1.0 - clamp(exp(-depth * depth), 0.0, 1.0));
    }
    return color;
}

#endif
