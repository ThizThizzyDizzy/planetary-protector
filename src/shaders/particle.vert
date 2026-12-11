#version 430 core
layout (location = 0) in vec3 aPos;
layout (location = 1) in vec3 aNormal;
layout (location = 2) in vec2 aTexCoord;

layout (std430, binding = 0) buffer ModelMatricies {
    mat4 models[];
};
layout (std430, binding = 1) buffer InstanceData {
    vec4 colors[];
};

out vec2 texCoord;
out vec4 instanceColor;
flat out float softDepth;

uniform mat4 model;
uniform mat4 view;
uniform mat4 projection;

void main(){
#ifdef INSTANCED
    mat4 instanceModel = models[gl_InstanceID];
    instanceColor = colors[gl_InstanceID];
#else
    mat4 instanceModel = model;
    instanceColor = vec4(1.0);
#endif
    gl_Position = projection * view * instanceModel * vec4(aPos, 1.0);
    // Move depth toward the front of the puff without changing its screen position.
    float radius = length(instanceModel[0].xyz) * 0.25;
    softDepth = abs(projection[2][2] * view[2][2]) * radius * 0.5;
    gl_Position.z -= 1.5 * softDepth * gl_Position.w;
    texCoord = aTexCoord;
}
