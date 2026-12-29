// SPDX-License-Identifier: Apache-2.0
// Single-pass adaptation of the JL-Mod Plus LCD GLES2 effect:
// https://github.com/H3nb/JL-Mod-Plus/blob/3fa48d84c6b94dbd654b9f67e868bd586c312eb6/app/src/main/assets/shaders/effects/lcd.fsh
// J2MEX fuses its sharp-bilinear source sampling with the LCD treatment,
// replacing the intermediate upscale framebuffer.
#version 100
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

uniform sampler2D uTexture;
uniform vec2 uScreenSize;
uniform vec2 uOutputSize;
uniform vec2 uOutputOffset;
uniform vec2 uSrcSize;
uniform float uRenderScale;
uniform float uGridStrength;
uniform float uSubpixelStrength;
uniform float uLcdBrightness;

varying vec2 vTexCoord;
varying vec2 vPixCoord;

const float SHARPNESS = 1.0;
const float PI = 3.14159265359;
const float TWO_PI = 6.28318530718;

vec3 sampleUpscaled(vec2 outputPixel) {
    vec2 scale = uOutputSize / uSrcSize;
    vec2 position = outputPixel / scale;
    vec2 fraction = fract(position);
    vec2 sharp = mix(vec2(0.5), fraction, clamp(SHARPNESS, 0.0, 1.0));
    vec2 sourceUv = (floor(position) + sharp) / uSrcSize;
    return texture2D(uTexture, sourceUv).rgb;
}

float filteredGridBorder(float guestPixel, float footprint) {
    if (footprint >= 1.0) return 0.0;
    // (0.5 + 0.5*cos(t))^2 = 3/8 + cos(t)/2 + cos(2*t)/8.
    // Integrate both harmonics over one output pixel.
    float x = PI * footprint;
    float first = x < 0.001 ? 1.0 : sin(x) / x;
    // Put the border peak on the logical-pixel boundary; fragment centers then
    // receive the same attenuation from both sides of the pixel cell.
    float phase = cos(TWO_PI * guestPixel);
    float average = 0.375 + 0.5 * first * phase
        + 0.125 * first * cos(x) * (2.0 * phase * phase - 1.0);
    float visibility = clamp(2.0 * (1.0 - footprint), 0.0, 1.0);
    return clamp(average * visibility, 0.0, 1.0);
}

void main() {
    vec3 color = sampleUpscaled(vPixCoord);
    vec2 logicalSize = uSrcSize / max(uRenderScale, 1.0);
    vec2 logicalPixel = vTexCoord * logicalSize;
    float footprint = logicalSize.x / max(uOutputSize.x, 1.0);
    vec2 border = vec2(
        filteredGridBorder(logicalPixel.x, footprint),
        filteredGridBorder(logicalPixel.y,
            logicalSize.y / max(uOutputSize.y, 1.0)));
    float grid = 1.0 - uGridStrength *
        (1.0 - (1.0 - border.x) * (1.0 - border.y));
#ifdef GL_FRAGMENT_PRECISION_HIGH
    float stripe = mod(floor(logicalPixel.x * 3.0), 3.0);
#else
    float stripe = mod(floor(logicalPixel.x), 3.0);
#endif
    float maskVisibility = clamp((uOutputSize.x / max(logicalSize.x, 1.0)
        - 1.0) * 0.5, 0.0, 1.0);
    vec3 subpixel = stripe < 1.0 ? vec3(1.0, 0.68, 0.68) :
        (stripe < 2.0 ? vec3(0.68, 1.0, 0.68) : vec3(0.68, 0.68, 1.0));
    vec3 rgb = color * grid
        * mix(vec3(1.0), subpixel, uSubpixelStrength * maskVisibility)
        * uLcdBrightness;
    gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
}
