#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_143 [[color(0)]];
};

struct main0_in
{
    float2 m_11 [[user(locn0)]];
    float4 m_15 [[user(locn1), flat]];
    float4 m_41 [[user(locn2), flat]];
    float4 m_144 [[user(locn3), flat]];
    float4 m_50 [[user(locn4), flat]];
    float4 m_83 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _39 [[texture(0)]], sampler _39Smplr [[sampler(0)]])
{
    main0_out out = {};
    float4 _48 = _39.sample(_39Smplr, mix(in.m_41.xy, in.m_41.zw, fast::clamp((in.m_11 - in.m_15.xy) / fast::max(in.m_15.zw - in.m_15.xy, float2(9.9999997473787516355514526367188e-05)), float2(0.0), float2(1.0))));
    float2 _57 = (in.m_50.zw - in.m_50.xy) * 0.5;
    float2 _64 = in.m_11 - (in.m_50.xy + _57);
    float _170;
    if (_64.y < 0.0)
    {
        float _169;
        if (_64.x < 0.0)
        {
            _169 = in.m_83.x;
        }
        else
        {
            _169 = in.m_83.y;
        }
        _170 = _169;
    }
    else
    {
        float _168;
        if (_64.x < 0.0)
        {
            _168 = in.m_83.w;
        }
        else
        {
            _168 = in.m_83.z;
        }
        _170 = _168;
    }
    float2 _114 = (abs(_64) - _57) + float2(_170);
    float _128 = (length(fast::max(_114, float2(0.0))) + fast::min(fast::max(_114.x, _114.y), 0.0)) - _170;
    float _132 = fwidth(_128);
    float _136 = fast::clamp(0.5 - (_128 / fast::max(_132, 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
    if (_136 <= 0.0)
    {
        discard_fragment();
    }
    out.m_143 = float4(in.m_144.xyz * _48.xyz, (in.m_144.w * _48.w) * _136);
    return out;
}

