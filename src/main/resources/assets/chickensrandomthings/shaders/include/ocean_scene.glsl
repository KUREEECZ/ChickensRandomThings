uniform float GameTime;
uniform mat4 OceanInverseViewProjection;
uniform vec2 OceanViewportSize;
uniform vec2 OceanObserverXZ;
uniform vec3 OceanCameraOffset;
out vec4 fragColor;

const vec3 SUN_DIRECTION = vec3(0.0, 0.390151, 0.920751);
const vec3 SUN_COLOR = vec3(1.0, 0.94, 0.82);
const float EYE_HEIGHT = 1.15;
const float SURFACE_HEIGHT_BOUND = 0.26;
const float TAU = 6.28318530718;

vec3 clearSky(vec3 direction) {
    // Display-calibrated blues: a clear blue zenith and pale blue haze near the horizon.
    // These are linear values before the tone mapping below, not display-space RGB colours.
    float elevation = max(direction.y, 0.0) / 0.25;
    float horizonHaze = 1.0 / (1.0 + elevation * elevation * elevation * elevation);
    vec3 color = mix(vec3(0.20, 0.57, 2.10), vec3(0.60, 0.92, 2.40), horizonHaze);
    float angleSquared = max(2.0 * (1.0 - dot(direction, SUN_DIRECTION)), 0.0);
    // An enlarged soft light source and overlapping glare lobes, with no hard disc edge.
    float core = 14.0 * exp(-angleSquared / (2.0 * 0.025 * 0.025));
    float bloom = 1.20 * exp(-angleSquared / (2.0 * 0.080 * 0.080));
    float halo = 0.24 * exp(-angleSquared / (2.0 * 0.230 * 0.230));
    color += SUN_COLOR * (core + bloom + halo);
    return color;
}

// The low octaves describe actual surface height; higher octaves add fine reflection detail.
// Both use the same anchored field, so the foreground has depth as the observer moves.
vec3 waves(vec2 p, float time, float pixelSpan, int octaveCount) {
    // Minecraft's GameTime uniform wraps every 20 minutes. Periodic phases and drift keep that seam invisible.
    float loop = time * (TAU / 1200.0);
    vec2 slowDrift = vec2(sin(loop) * 3.44, cos(loop) * 2.29);
    vec3 warpX = noiseGradient(p * 0.12 + slowDrift);
    vec3 warpZ = noiseGradient(p * 0.12 + vec2(37.0, 19.0) - slowDrift);
    vec2 displaced = p + (vec2(warpX.x, warpZ.x) - 0.5) * 2.6;
    mat2 jacobian = mat2(1.0 + warpX.y * 0.312, warpZ.y * 0.312,
                        warpX.z * 0.312, 1.0 + warpZ.z * 0.312);
    vec3 wave = vec3(0.0);
    // Both broad swells and fine ripples come from warped noise, avoiding coherent sine bands.
    mat2 basis = mat2(0.8, -0.6, 0.6, 0.8);
    float frequency = 0.22;
    float amplitude = 0.34;
    for (int i = 0; i < octaveCount; ++i) {
        float driftCycles = 1.0 + float(i);
        vec2 drift = vec2(sin(loop * driftCycles) * 11.46, cos(loop * driftCycles) * 7.64)
                * (1.0 + float(i) * 0.23) / driftCycles;
        vec3 ripple = noiseGradient(basis * displaced * frequency + drift);
        float footprint = pixelSpan * frequency;
        float visible = exp(-0.30 * footprint * footprint);
        wave.x += (ripple.x - 0.5) * amplitude * visible;
        wave.yz += transpose(jacobian) * transpose(basis) * ripple.yz * amplitude * frequency * visible;
        frequency *= 2.03;
        amplitude *= 0.44;
        basis *= mat2(0.36, -0.932952, 0.932952, 0.36);
    }
    return wave;
}

float surfaceError(vec3 origin, vec3 ray, float distance, float time, float strength) {
    vec3 point = origin + ray * distance;
    return point.y - waves(point.xz, time, 0.0, 2).x * strength;
}

float surfaceDistance(vec3 origin, vec3 ray, float planeDistance, float time) {
    // Foreground displacement supplies parallax and wave shape. Fade it before the distant horizon.
    float strength = 1.0 - smoothstep(8.0, 24.0, planeDistance);
    if (strength < 0.001) {
        return planeDistance;
    }
    float bound = SURFACE_HEIGHT_BOUND * strength;
    float nearDistance = (origin.y - bound) / -ray.y;
    float farDistance = (origin.y + bound) / -ray.y;
    float nearError = surfaceError(origin, ray, nearDistance, time, strength);
    float farError = surfaceError(origin, ray, farDistance, time, strength);
    float distance = planeDistance;
    // A small bounded height-field solve, not a water simulation or an unbounded raymarch.
    for (int i = 0; i < 4; ++i) {
        float weight = clamp(nearError / max(nearError - farError, 0.00001), 0.08, 0.92);
        distance = mix(nearDistance, farDistance, weight);
        float error = surfaceError(origin, ray, distance, time, strength);
        if (error > 0.0) {
            nearDistance = distance;
            nearError = error;
        } else {
            farDistance = distance;
            farError = error;
        }
    }
    // The clamped probes keep the bracket shrinking, but the last probe is not the hit.
    // Returning it makes the sampled wave position jump when a probe changes sides.
    // Interpolate the final signed-error bracket, preserving a continuous surface position
    // without another height/noise evaluation.
    float finalWeight = clamp(nearError / max(nearError - farError, 0.00001), 0.0, 1.0);
    return mix(nearDistance, farDistance, finalWeight);
}

vec3 ocean(vec3 origin, vec3 ray, float time, float planeDistance, vec2 dpdx, vec2 dpdy, float horizonWidth) {
    float distance = surfaceDistance(origin, ray, planeDistance, time);
    vec2 p = origin.xz + ray.xz * distance;
    float footprint = max(length(dpdx), length(dpdy));
    vec3 wave = waves(p, time, footprint, 7);
    vec3 normal = normalize(vec3(-wave.y, 1.0, -wave.z));
    vec3 reflection = reflect(ray, normal);
    float fresnel = 0.02 + 0.98 * pow(1.0 - max(dot(normal, -ray), 0.0), 5.0);

    // At steep angles Fresnel reflections are weak. Facet lighting and crest colour still need
    // to describe the nearby surface, rather than flattening the top face into uniform blue.
    float crest = smoothstep(-0.24, 0.24, wave.x);
    float sunFacing = max(dot(normal, SUN_DIRECTION), 0.0);
    vec3 water = mix(vec3(0.0015, 0.022, 0.042), vec3(0.0035, 0.064, 0.100), crest);
    water *= 0.35 + 1.75 * sunFacing;
    vec3 color = mix(water, clearSky(reflection), fresnel);
    float reflectedSun = max(dot(reflection, SUN_DIRECTION), 0.0);
    float sharpness = mix(600.0, 100.0, clamp(footprint * 0.5, 0.0, 1.0));
    color += SUN_COLOR * (6.0 * pow(reflectedSun, sharpness) + 0.025 * pow(reflectedSun, 16.0));
    // Atmospheric distance softens fine detail while leaving a readable, level ocean horizon.
    float haze = 1.0 - exp(-distance * 0.0020);
    color = mix(color, vec3(0.065, 0.29, 0.42), haze * 0.85);
    float horizonBlend = smoothstep(-max(horizonWidth, 0.00005), 0.0, ray.y);
    return mix(color, clearSky(ray), horizonBlend);
}

void main() {
    vec2 screen = gl_FragCoord.xy / OceanViewportSize * 2.0 - 1.0;
    vec4 nearPoint = OceanInverseViewProjection * vec4(screen, -1.0, 1.0);
    vec4 farPoint = OceanInverseViewProjection * vec4(screen, 0.5, 1.0);
    // Subtract two unprojected points to cancel camera/bob translation. Face depth never enters this ray.
    vec3 ray = normalize(farPoint.xyz / farPoint.w - nearPoint.xyz / nearPoint.w);
    vec3 origin = vec3(OceanObserverXZ.x, EYE_HEIGHT, OceanObserverXZ.y) + OceanCameraOffset;
    float time = GameTime * 1200.0;
    float distance = origin.y / max(-ray.y, 0.00008);
    vec2 p = origin.xz + ray.xz * distance;
    // Evaluate derivatives before the sky/water branch so horizon quads have well-defined footprints.
    vec2 dpdx = dFdx(p);
    vec2 dpdy = dFdy(p);
    float horizonWidth = fwidth(ray.y);
    vec3 color = ray.y >= 0.0 ? clearSky(ray) : ocean(origin, ray, time, distance, dpdx, dpdy, horizonWidth);
    // Compress the sun highlights into the ordinary Minecraft framebuffer and convert to display color.
    color = vec3(1.0) - exp(-color * 1.15);
    color = pow(max(color, vec3(0.0)), vec3(1.0 / 2.2));
    fragColor = vec4(color, 1.0);
}
