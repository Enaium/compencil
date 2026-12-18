#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_205 [[color(0)]];
};

struct main0_in
{
    float2 m_22 [[user(locn0)]];
    float4 m_12 [[user(locn1), flat]];
    float4 m_48 [[user(locn2), flat]];
    float4 m_206 [[user(locn3), flat]];
    float4 m_104 [[user(locn4), flat]];
    float4 m_147 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]])
{
    main0_out out = {};
    float2 _19 = (in.m_12.zw - in.m_12.xy) * 0.5;
    float2 _28 = in.m_22 - (in.m_12.xy + _19);
    float _230;
    if (_28.y < 0.0)
    {
        float _229;
        if (_28.x < 0.0)
        {
            _229 = in.m_48.x;
        }
        else
        {
            _229 = in.m_48.y;
        }
        _230 = _229;
    }
    else
    {
        float _228;
        if (_28.x < 0.0)
        {
            _228 = in.m_48.w;
        }
        else
        {
            _228 = in.m_48.z;
        }
        _230 = _228;
    }
    float2 _79 = (abs(_28) - _19) + float2(_230);
    float _93 = (length(fast::max(_79, float2(0.0))) + fast::min(fast::max(_79.x, _79.y), 0.0)) - _230;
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
    float _238;
    if (_117)
    {
        float2 _126 = (in.m_104.zw - in.m_104.xy) * 0.5;
        float2 _133 = in.m_22 - (in.m_104.xy + _126);
        float _233;
        if (_133.y < 0.0)
        {
            float _232;
            if (_133.x < 0.0)
            {
                _232 = in.m_147.x;
            }
            else
            {
                _232 = in.m_147.y;
            }
            _233 = _232;
        }
        else
        {
            float _231;
            if (_133.x < 0.0)
            {
                _231 = in.m_147.w;
            }
            else
            {
                _231 = in.m_147.z;
            }
            _233 = _231;
        }
        float2 _175 = (abs(_133) - _126) + float2(_233);
        float _189 = (length(fast::max(_175, float2(0.0))) + fast::min(fast::max(_175.x, _175.y), 0.0)) - _233;
        _238 = fast::min(_103, fast::clamp(0.5 - (_189 / fast::max(fwidth(_189), 9.9999997473787516355514526367188e-05)), 0.0, 1.0));
    }
    else
    {
        _238 = _103;
    }
    if (_238 <= 0.0)
    {
        discard_fragment();
    }
    out.m_205 = float4(in.m_206.xyz, in.m_206.w * _238);
    return out;
}

