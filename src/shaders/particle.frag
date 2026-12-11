#version 430 core
out vec4 FragColor;
in vec2 texCoord;
in vec4 instanceColor;
flat in float softDepth;

layout(binding = 0) uniform sampler2D tex;
layout(binding = 1) uniform sampler2D opaqueDepth;

void main(){
    vec4 finalColor = texture(tex, texCoord) * instanceColor;
    float surface = texelFetch(opaqueDepth, ivec2(gl_FragCoord.xy), 0).r;
    finalColor.a *= smoothstep(0.0, softDepth, surface - gl_FragCoord.z);
    FragColor = finalColor;
}
