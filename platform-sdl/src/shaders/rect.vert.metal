#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct _46
{
    float4 _m0;
};

struct main0_out
{
    float2 m_22 [[user(locn0)]];
    float4 m_33 [[user(locn1)]];
    float4 m_35 [[user(locn2)]];
    float4 gl_Position [[position]];
};

struct main0_in
{
    float4 m_25 [[attribute(0)]];
    float4 m_36 [[attribute(1)]];
};

vertex main0_out main0(main0_in in [[stage_in]], constant _46& _48 [[buffer(0)]], uint gl_VertexIndex [[vertex_id]])
{
    main0_out out = {};
    out.m_22 = mix(in.m_25.xy, in.m_25.zw, float2(float(int(gl_VertexIndex) & 1), float(int(gl_VertexIndex) >> 1)));
    out.m_33 = in.m_25;
    out.m_35 = in.m_36;
    out.gl_Position = float4(((out.m_22 / _48._m0.xy) * float2(2.0, -2.0)) + float2(-1.0, 1.0), 0.0, 1.0);
    return out;
}

