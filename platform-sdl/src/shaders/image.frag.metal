#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_158 [[color(0)]];
};

struct main0_in
{
    float2 m_11 [[user(locn0)]];
    float4 m_15 [[user(locn1), flat]];
    float4 m_41 [[user(locn2), flat]];
    float4 m_159 [[user(locn3), flat]];
    float4 m_52 [[user(locn4), flat]];
    float4 m_102 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _39 [[texture(0)]], sampler _39Smplr [[sampler(0)]])
{
    main0_out out = {};
    float4 _48 = _39.sample(_39Smplr, mix(in.m_41.xy, in.m_41.zw, fast::clamp((in.m_11 - in.m_15.xy) / fast::max(in.m_15.zw - in.m_15.xy, float2(9.9999997473787516355514526367188e-05)), float2(0.0), float2(1.0))));
    bool _61 = in.m_52.z > in.m_52.x;
    bool _71;
    if (_61)
    {
        _71 = in.m_52.w > in.m_52.y;
    }
    else
    {
        _71 = _61;
    }
    float _186;
    if (_71)
    {
        float2 _81 = (in.m_52.zw - in.m_52.xy) * 0.5;
        float2 _88 = in.m_11 - (in.m_52.xy + _81);
        float _185;
        if (_88.y < 0.0)
        {
            float _184;
            if (_88.x < 0.0)
            {
                _184 = in.m_102.x;
            }
            else
            {
                _184 = in.m_102.y;
            }
            _185 = _184;
        }
        else
        {
            float _183;
            if (_88.x < 0.0)
            {
                _183 = in.m_102.w;
            }
            else
            {
                _183 = in.m_102.z;
            }
            _185 = _183;
        }
        float2 _130 = (abs(_88) - _81) + float2(_185);
        float _144 = (length(fast::max(_130, float2(0.0))) + fast::min(fast::max(_130.x, _130.y), 0.0)) - _185;
        _186 = fast::clamp(0.5 - (_144 / fast::max(fwidth(_144), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
    }
    else
    {
        _186 = 1.0;
    }
    if (_186 <= 0.0)
    {
        discard_fragment();
    }
    out.m_158 = float4(in.m_159.xyz * _48.xyz, (in.m_159.w * _48.w) * _186);
    return out;
}

