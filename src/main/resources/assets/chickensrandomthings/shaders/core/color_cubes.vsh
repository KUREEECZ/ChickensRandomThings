#version 150
in vec3 Position;
in vec4 Color;
in vec3 Normal;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 CubeObserver;
uniform float CubeRotationPhase;
out vec3 relativePosition;
flat out vec2 material;

vec3 rotate(vec3 point, vec3 axis, float sine, float cosine) {
    return point * cosine + cross(axis, point) * sine + axis * dot(axis, point) * (1.0 - cosine);
}

void main() {
    vec3 cell = floor(Position / 12.0) * 12.0 + 6.0;
    vec3 pivot = cell + Color.rgb * 2.0 - 1.0;
    vec3 offset = Position - pivot;
    vec3 normal = normalize(Normal);
    // This uniform branch also gives the GPU benchmark a stationary comparison.
    if (CubeRotationPhase != 0.0) {
        vec3 axis = normalize(vec3(Color.r - 0.5, 0.45 + Color.g, Color.b - 0.5));
        float turns = 2.0 + floor(fract(Color.r * 7.0 + Color.g * 13.0) * 4.0);
        float direction = Color.b < 0.5 ? -1.0 : 1.0;
        float angle = CubeRotationPhase * turns * direction;
        float sine = sin(angle), cosine = cos(angle);
        offset = rotate(offset, axis, sine, cosine);
        normal = rotate(normal, axis, sine, cosine);
    }
    vec3 center = mod(pivot - CubeObserver + 54.0, 108.0) - 54.0;
    relativePosition = center + offset;
    float shade = 0.72 + 0.28 * max(dot(normal, normalize(vec3(-0.35, 0.8, 0.48))), 0.0);
    material = vec2(shade, Color.a);
    gl_Position = ProjMat * ModelViewMat * vec4(relativePosition, 1.0);
}
