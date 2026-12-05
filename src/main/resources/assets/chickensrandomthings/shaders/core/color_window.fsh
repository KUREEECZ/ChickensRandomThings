#version 150

uniform mat4 ColorInverseViewProjection;
uniform vec2 ColorViewportSize;
uniform sampler2D Sampler0;
uniform float ColorCubesReady;
flat in vec3 windowColor;
out vec4 fragColor;

void main() {
    vec2 screen = gl_FragCoord.xy / ColorViewportSize * 2.0 - 1.0;
    vec4 nearPoint = ColorInverseViewProjection * vec4(screen, -1.0, 1.0);
    vec4 farPoint = ColorInverseViewProjection * vec4(screen, 0.5, 1.0);
    // Two unprojected points cancel bob translation. The sky's direction is independent
    // of the block's orientation and depth, so adjoining windows share one atmosphere.
    vec3 ray = normalize(farPoint.xyz / farPoint.w - nearPoint.xyz / nearPoint.w);

    // The chosen dye is the atmosphere's horizon/fog color. A cooler, deeper zenith
    // and diffuse skylight give it depth without terrain, a floor, clouds, or textures.
    vec3 fog = windowColor;
    vec3 zenith = fog * vec3(0.52, 0.64, 0.86);
    float elevation = pow(max(ray.y, 0.0), 0.60);
    vec3 sky = mix(fog, zenith, elevation);
    vec3 lightDirection = normalize(vec3(-0.45, 0.70, 0.55));
    float light = pow(max(dot(ray, lightDirection), 0.0), 6.0) * elevation * 0.14;
    sky = mix(sky, mix(fog, vec3(1.0), 0.22), light);

    // Looking down enters denser, gently shaded fog; there is no ground-plane intersection.
    vec3 deepFog = fog * mix(0.78, 1.0, exp(min(ray.y, 0.0) * 2.5));
    float horizon = smoothstep(-0.08, 0.08, ray.y);
    vec3 color = mix(deepFog, sky, horizon);
    if (ColorCubesReady > 0.5) {
        vec4 cube = texture(Sampler0, gl_FragCoord.xy / ColorViewportSize);
        vec2 material = cube.rg / max(cube.a, 0.001);
        vec3 cubeColor = min(windowColor * material.x * mix(0.85, 1.15, material.y), vec3(1.0));
        color = mix(color, cubeColor, cube.a);
    }
    fragColor = vec4(color, 1.0);
}
