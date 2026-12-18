#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_224 [[color(0)]];
};

struct main0_in
{
    float2 m_22 [[user(locn0)]];
    float4 m_12 [[user(locn1), flat]];
    float4 m_48 [[user(locn2), flat]];
    float4 m_216 [[user(locn3), flat]];
    float4 m_218 [[user(locn4), flat]];
    float4 m_206 [[user(locn5), flat]];
    float4 m_104 [[user(locn6), flat]];
    float4 m_147 [[user(locn7), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]])
{
    main0_out out = {};
    float2 _19 = (in.m_12.zw - in.m_12.xy) * 0.5;
    float2 _28 = in.m_22 - (in.m_12.xy + _19);
    float _249;
    if (_28.y < 0.0)
    {
        float _248;
        if (_28.x < 0.0)
        {
            _248 = in.m_48.x;
        }
        else
        {
            _248 = in.m_48.y;
        }
        _249 = _248;
    }
    else
    {
        float _247;
        if (_28.x < 0.0)
        {
            _247 = in.m_48.w;
        }
        else
        {
            _247 = in.m_48.z;
        }
        _249 = _247;
    }
    float2 _79 = (abs(_28) - _19) + float2(_249);
    float _93 = (length(fast::max(_79, float2(0.0))) + fast::min(fast::max(_79.x, _79.y), 0.0)) - _249;
    float _97 = fwidth(_93);
    float _103 = fast::clamp(0.5 - (_93 / fast::max(_97, 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
    bool _109 = in.m_104.z > in.m_104.x;
    bool _117;
    if (_109)
    {
        _117 = in.m_104.w > in.m_104.y;
    }
    else
    {
        _117 = _109;
    }
    float _257;
    if (_117)
    {
        float2 _126 = (in.m_104.zw - in.m_104.xy) * 0.5;
        float2 _133 = in.m_22 - (in.m_104.xy + _126);
        float _252;
        if (_133.y < 0.0)
        {
            float _251;
            if (_133.x < 0.0)
            {
                _251 = in.m_147.x;
            }
            else
            {
                _251 = in.m_147.y;
            }
            _252 = _251;
        }
        else
        {
            float _250;
            if (_133.x < 0.0)
            {
                _250 = in.m_147.w;
            }
            else
            {
                _250 = in.m_147.z;
            }
            _252 = _250;
        }
        float2 _175 = (abs(_133) - _126) + float2(_252);
        float _189 = (length(fast::max(_175, float2(0.0))) + fast::min(fast::max(_175.x, _175.y), 0.0)) - _252;
        _257 = fast::min(_103, fast::clamp(0.5 - (_189 / fast::max(fwidth(_189), 9.9999997473787516355514526367188e-05)), 0.0, 1.0));
    }
    else
    {
        _257 = _103;
    }
    if (_257 <= 0.0)
    {
        discard_fragment();
    }
    float4 _222 = mix(in.m_216, in.m_218, float4(fast::clamp(dot(in.m_22 - in.m_206.xy, in.m_206.zw), 0.0, 1.0)));
    out.m_224 = float4(_222.xyz, _222.w * _257);
    return out;
}

