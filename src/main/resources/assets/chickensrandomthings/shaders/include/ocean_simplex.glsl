// Based on the MIT-licensed 2D simplex noise by Ian McEwan/Ashima Arts and Stefan Gustavson.
// Analytic spatial derivatives added for the ocean's height field and surface normals.
// Original source: https://github.com/stegu/webgl-noise/blob/master/src/noise2D.glsl
// Copyright (C) 2011 Ashima Arts. See META-INF/licenses/webgl-noise-MIT.txt in this mod.

vec3 oceanMod289(vec3 x) {
    return x - floor(x * (1.0 / 289.0)) * 289.0;
}

vec3 oceanPermute(vec3 x) {
    return oceanMod289(((x * 34.0) + 10.0) * x);
}

vec3 noiseGradient(vec2 p) {
    // Match the broad feature size of the original value noise.
    const float domainScale = 0.5;
    vec2 v = p * domainScale;
    const vec4 C = vec4(0.211324865405187, 0.366025403784439, -0.577350269189626, 0.024390243902439);
    vec2 cell = floor(v + dot(v, C.yy));
    vec2 x0 = v - cell + dot(cell, C.xx);
    vec2 offset = x0.x > x0.y ? vec2(1.0, 0.0) : vec2(0.0, 1.0);
    vec4 x12 = x0.xyxy + C.xxzz;
    x12.xy -= offset;
    cell -= floor(cell * (1.0 / 289.0)) * 289.0;
    vec3 perm = oceanPermute(oceanPermute(cell.y + vec3(0.0, offset.y, 1.0))
            + cell.x + vec3(0.0, offset.x, 1.0));

    vec3 x = 2.0 * fract(perm * C.www) - 1.0;
    vec3 gy = abs(x) - 0.5;
    vec3 gx = x - floor(x + 0.5);
    vec3 normalization = 1.79284291400159 - 0.85373472095314 * (gx * gx + gy * gy);
    gx *= normalization;
    gy *= normalization;

    vec3 px = vec3(x0.x, x12.x, x12.z);
    vec3 py = vec3(x0.y, x12.y, x12.w);
    vec3 t = max(0.5 - px * px - py * py, 0.0);
    vec3 t2 = t * t;
    vec3 t3 = t2 * t;
    vec3 t4 = t2 * t2;
    vec3 projection = gx * px + gy * py;
    float value = 130.0 * dot(t4, projection);
    vec2 derivative = 130.0 * vec2(dot(t4, gx) - 8.0 * dot(t3 * projection, px),
                                  dot(t4, gy) - 8.0 * dot(t3 * projection, py));
    return vec3(0.5 + 0.5 * value, derivative * (0.5 * domainScale));
}
