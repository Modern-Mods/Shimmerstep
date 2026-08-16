#version 150

#moj_import <fog.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out float vertexDistance;
out vec4 vertexColor;
out vec2 instanceData;
out vec3 localNormal;
out vec3 viewPosition;
out vec3 viewNormal;

void main() {
    vec4 position = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * position;

    vertexDistance = length(position.xyz);
    vertexColor = Color;
    instanceData = UV0;
    localNormal = Normal;
    viewPosition = position.xyz;
    viewNormal = mat3(ModelViewMat) * Normal;
}
