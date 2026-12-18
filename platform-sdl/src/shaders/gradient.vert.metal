#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct _11
{
    float4 _m0;
};

struct main0_out
{
    float2 m_32 [[user(locn0)]];
    float4 m_42 [[user(locn1)]];
    float4 m_45 [[user(locn2)]];
    float4 m_48 [[user(locn3)]];
    float4 m_51 [[user(locn4)]];
    float4 m_54 [[user(locn5)]];
    float4 m_57 [[user(locn6)]];
    float4 m_60 [[user(locn7)]];
    float4 gl_Position [[position]];
};

struct main0_in
{
    float4 m_34 [[attribute(0)]];
    float4 m_43 [[attribute(1)]];
    float4 m_46 [[attribute(2)]];
    float4 m_49 [[attribute(3)]];
    float4 m_52 [[attribute(4)]];
    float4 m_55 [[attribute(5)]];
    float4 m_58 [[attribute(6)]];
    float4 m_61 [[attribute(7)]];
};

vertex main0_out main0(main0_in in [[stage_in]], constant _11& _13 [[buffer(0)]], uint gl_VertexIndex [[vertex_id]])
{
    main0_out out = {};
    out.m_32 = mix(in.m_34.xy, in.m_34.zw, float2(float(int(gl_VertexIndex) & 1), float(int(gl_VertexIndex) >> 1)));
    out.m_42 = in.m_43;
    out.m_45 = in.m_46;
    out.m_48 = in.m_49;
    out.m_51 = in.m_52;
    out.m_54 = in.m_55;
    out.m_57 = in.m_58;
    out.m_60 = in.m_61;
    out.gl_Position = float4(((out.m_32 / _13._m0.xy) * float2(2.0, -2.0)) + float2(-1.0, 1.0), 0.0, 1.0);
    return out;
}

