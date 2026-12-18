#ifdef VSH

vec4 diffuseLight(vec4 color) {
    vec3 normal = gl_NormalMatrix * gl_Normal;
    if (dot(normal, normal) < 1.0e-6) return color;
    normal = normalize(normal);
    vec3 light = gl_LightModel.ambient.rgb
            + gl_LightSource[0].ambient.rgb
            + max(dot(normal, normalize(gl_LightSource[0].position.xyz)), 0.0) * gl_LightSource[0].diffuse.rgb
            + gl_LightSource[1].ambient.rgb
            + max(dot(normal, normalize(gl_LightSource[1].position.xyz)), 0.0) * gl_LightSource[1].diffuse.rgb;
    return vec4(clamp(color.rgb * light, 0.0, 1.0), color.a);
}

#endif
