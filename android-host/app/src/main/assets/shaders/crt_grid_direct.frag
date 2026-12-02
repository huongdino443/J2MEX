// Single-pass CRT Grid: sharp-bilinear source sampling and CRT treatment.
// The sampling stage preserves the former sharp-bilinear mapping without an FBO.
#version 100
precision highp float;

uniform sampler2D uTexture;
uniform vec2 uScreenSize;
uniform vec2 uOutputSize;
uniform vec2 uOutputOffset;
uniform vec2 uSrcSize;

varying vec2 vTexCoord;
varying vec2 vPixCoord;

const float SHARPNESS = 1.0;
const float MASK_DARK = 0.25;
const float SCANLINE_DARK = 0.22;
const float BRIGHTNESS = 1.12;
const float BLOOM_STRENGTH = 0.06;
const float WARM_R = 1.03;
const float WARM_B = 0.97;
const float VIGNETTE = 0.10;
const float CONTRAST = 1.05;

vec3 sampleUpscaled(vec2 outputPixel) {
    vec2 scale = uOutputSize / uSrcSize;
    vec2 position = outputPixel / scale;
    vec2 fraction = fract(position);
    vec2 sharp = mix(vec2(0.5), fraction, clamp(SHARPNESS, 0.0, 1.0));
    vec2 sourceUv = (floor(position) + sharp) / uSrcSize;
    return texture2D(uTexture, sourceUv).rgb;
}

void main() {
    vec3 color = sampleUpscaled(vPixCoord);
    vec3 blur = (
        sampleUpscaled(vPixCoord + vec2(1.0, 0.0)) +
        sampleUpscaled(vPixCoord + vec2(-1.0, 0.0)) +
        sampleUpscaled(vPixCoord + vec2(0.0, 1.0)) +
        sampleUpscaled(vPixCoord + vec2(0.0, -1.0))
    ) * 0.25;
    float lum = dot(color, vec3(0.299, 0.587, 0.114));
    color += blur * BLOOM_STRENGTH * smoothstep(0.65, 1.0, lum);

    float stripe = mod(gl_FragCoord.x, 3.0);
    float d = MASK_DARK;
    vec3 mask = vec3(1.0 - d);
    if      (stripe < 0.5) mask.r = 1.0;
    else if (stripe < 1.5) mask.g = 1.0;
    else                   mask.b = 1.0;
    color *= mask;
    color *= 3.0 / (3.0 - 2.0 * d);

    color.r *= WARM_R;
    color.b *= WARM_B;

    float row = mod(gl_FragCoord.y, 2.0);
    float scan = (row < 1.0) ? 1.0 : (1.0 - SCANLINE_DARK);
    color *= scan;

    color = (color - 0.5) * CONTRAST + 0.5;
    vec2 vUv = vTexCoord - 0.5;
    float vig = 1.0 - dot(vUv, vUv) * VIGNETTE * 2.0;
    color *= clamp(vig, 0.0, 1.0);
    color *= BRIGHTNESS;
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
