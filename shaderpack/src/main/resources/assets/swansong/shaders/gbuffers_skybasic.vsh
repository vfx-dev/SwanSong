#version 120

varying vec4 glcolor;

void main() {
    gl_Position = ftransform();
    gl_FogFragCoord = length((gl_ModelViewMatrix * gl_Vertex).xyz);
    glcolor = gl_Color;
}
