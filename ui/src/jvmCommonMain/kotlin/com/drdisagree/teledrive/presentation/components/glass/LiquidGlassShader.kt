package com.drdisagree.teledrive.presentation.components.glass

internal const val LIQUID_GLASS_SHADER = """
uniform shader content;
uniform float2 center;
uniform float2 halfSize;
uniform float radius;
uniform float thickness;
uniform float intensity;
uniform float index;
uniform float4 tint;

float shape(float2 p) {
    float2 q = abs(p) - halfSize + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 coord) {
    float2 p = coord - center;
    float edge = shape(p);
    float depth = min(edge, 0.0);
    float slopeX = shape(p + float2(1.0, 0.0)) - edge;
    float slopeY = shape(p + float2(0.0, 1.0)) - edge;
    float cosA = max(thickness + depth, 0.0) / thickness;
    float sinA = sqrt(max(1.0 - cosA * cosA, 0.0));
    float3 normal = normalize(float3(slopeX * cosA, slopeY * cosA, sinA));
    float3 ray = refract(float3(0.0, 0.0, -1.0), normal, 1.0 / index);
    float height = depth < -thickness ? thickness : sqrt(max(depth * (-2.0 * thickness - depth), 0.0));
    float travel = (height + 8.0 * thickness) / max(-ray.z, 0.0001);
    float2 uv = coord + ray.xy * travel * intensity;
    uv = clamp(uv, center - halfSize + 0.5, center + halfSize - 0.5);
    half4 base = content.eval(uv);
    return half4(tint) + base * (1.0 - half(tint.a));
}
"""
