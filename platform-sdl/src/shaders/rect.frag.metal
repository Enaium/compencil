#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_35 [[color(0)]];
};

struct main0_in
{
    float2 m_11 [[user(locn0)]];
    float4 m_15 [[user(locn1), flat]];
    float4 m_36 [[user(locn2), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]])
{
    main0_out out = {};
    float2 _33 = fast::clamp(fast::min(in.m_11 - in.m_15.xy, in.m_15.zw - in.m_11) + float2(0.5), float2(0.0), float2(1.0));
    out.m_35 = float4(in.m_36.xyz, (in.m_36.w * _33.x) * _33.y);
    return out;
}

