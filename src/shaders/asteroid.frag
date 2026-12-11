#version 330 core
in vec2 texCoord;
out vec4 FragColor;

uniform sampler2D tex;
uniform sampler2D ore;
uniform vec4 oreTint;

void main(){
    vec4 stone = texture(tex, texCoord);
    if(oreTint.a > 0.0){
        vec4 deposit = texture(ore, texCoord) * oreTint;
        float baseAlpha = stone.a * (1.0 - deposit.a);
        stone.a = baseAlpha + deposit.a;
        stone.rgb = (stone.rgb * baseAlpha + deposit.rgb * deposit.a) / max(stone.a, 0.0001);
    }
    if(stone.a == 0.0)discard;
    FragColor = stone;
}
