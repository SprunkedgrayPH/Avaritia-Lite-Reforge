#version 120

uniform sampler2D light;

varying vec4 vertexColor;
varying vec2 texCoord0;
varying vec3 fPos;

void main() {
    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
    fPos = (gl_ModelViewMatrix * gl_Vertex).xyz;
    vertexColor = gl_Color * texture2D(light, clamp(gl_MultiTexCoord2.xy / 256.0, 0.5 / 16.0, 15.5 / 16.0));
    texCoord0 = gl_MultiTexCoord0.xy;
}
