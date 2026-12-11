#version 330 core
out vec4 FragColor;
in vec3 ourNormal;
in vec2 texCoord;
in vec4 instanceColor;

uniform sampler2D tex;
uniform vec4 color;
uniform vec4 noTex;

void main(){
    vec4 texel = texture(tex, texCoord);
    vec4 finalColor = (texel+noTex) * color * instanceColor;
    FragColor = finalColor;
}
