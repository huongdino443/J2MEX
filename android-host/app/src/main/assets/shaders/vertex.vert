// ============================================================================
//  vertex.vert  --  shared vertex shader for the phoneME GL pipeline
// ----------------------------------------------------------------------------
//  Used by the direct-to-screen CRT Grid and LCD shaders. This is the
//  standard Libretro/RetroArch "stock" vertex shader, trimmed to the
//  uniforms the single-pass presentation needs:
//
//    uniform vec2  uOutputOffset;   // (screen pass only) top-left of the
//                                   //   integer-scaled quad, in pixels
//    uniform vec2  uOutputSize;     // size of the scaled quad, in pixels
//    uniform vec2  uScreenSize;     // full viewport, in pixels
//
//  The vertex shader maps the unit quad (-1..1) into the centred
//  output rectangle so the fragment shader can work in source/output
//  pixel space - exactly like EKA2L1's
//  `stock.glsl` vertex stage.
//
//  GLSL ES 1.00 (compatible with every GLES 2.0 device, which is the
//  baseline phoneME is being raised to).
// ============================================================================
#version 100
precision highp float;

attribute vec2 aPosition;   // -1..1 quad
attribute vec2 aTexCoord;   //  0..1 uv

uniform vec2  uOutputOffset; // pixels (screen pass); 0 for upscale pass
uniform vec2  uOutputSize;   // pixels
uniform vec2  uScreenSize;   // pixels

varying vec2 vTexCoord;
varying vec2 vPixCoord;      // fragment position in output pixels

void main() {
    vTexCoord = aTexCoord;

    // Map the -1..1 quad into the centred integer-scaled rectangle.
    // Maps the quad to the configured output rectangle in the viewport.
    vec2 range   = uOutputSize / uScreenSize;        // 0..1 fraction
    vec2 origin  = uOutputOffset / uScreenSize * 2.0; // NDC offset
    vec2 pos     = (aPosition * 0.5 + 0.5) * range * 2.0 - 1.0 + origin;

    gl_Position  = vec4(pos, 0.0, 1.0);

    // pixel coordinate inside the output rect (0..uOutputSize)
    vPixCoord    = (aTexCoord * uOutputSize);
}
