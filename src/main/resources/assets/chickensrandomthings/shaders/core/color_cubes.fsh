#version 150
in vec3 relativePosition;
flat in vec2 material;
out vec4 fragColor;

void main() {
    float distance = length(relativePosition);
    float edge = max(max(abs(relativePosition.x), abs(relativePosition.y)), abs(relativePosition.z));
    float visibility = exp(-distance * 0.045) * smoothstep(3.0, 8.0, distance)
            * (1.0 - smoothstep(42.0, 52.0, edge));
    // Premultiplied material channels avoid dark borders during bilinear upsampling.
    fragColor = vec4(material * visibility, 0.0, visibility);
}
