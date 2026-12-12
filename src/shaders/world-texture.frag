#version 330 core
in vec2 texCoord;
out vec4 FragColor;

uniform sampler2D tex;
uniform vec4 color = vec4(1.0);

void main(){
    vec4 pixel = texture(tex, texCoord) * color;
    if(pixel.a == 0.0)discard;
    FragColor = pixel;
}
