#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_190 [[color(0)]];
};

struct main0_in
{
    float2 m_22 [[user(locn0)]];
    float4 m_12 [[user(locn1), flat]];
    float4 m_48 [[user(locn2), flat]];
    float4 m_191 [[user(locn3), flat]];
    float4 m_105 [[user(locn4), flat]];
    float4 m_132 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]])
{
    main0_out out = {};
    float2 _19 = (in.m_12.zw - in.m_12.xy) * 0.5;
    float2 _28 = in.m_22 - (in.m_12.xy + _19);
    float _215;
    if (_28.y < 0.0)
    {
        float _214;
        if (_28.x < 0.0)
        {
            _214 = in.m_48.x;
        }
        else
        {
            _214 = in.m_48.y;
        }
        _215 = _214;
    }
    else
    {
        float _213;
        if (_28.x < 0.0)
        {
            _213 = in.m_48.w;
        }
        else
        {
            _213 = in.m_48.z;
        }
        _215 = _213;
    }
    float2 _79 = (abs(_28) - _19) + float2(_215);
    float _93 = (length(fast::max(_79, float2(0.0))) + fast::min(fast::max(_79.x, _79.y), 0.0)) - _215;
    float _97 = fwidth(_93);
    float2 _111 = (in.m_105.zw - in.m_105.xy) * 0.5;
    float2 _118 = in.m_22 - (in.m_105.xy + _111);
    float _218;
    if (_118.y < 0.0)
    {
        float _217;
        if (_118.x < 0.0)
        {
            _217 = in.m_132.x;
        }
        else
        {
            _217 = in.m_132.y;
        }
        _218 = _217;
    }
    else
    {
        float _216;
        if (_118.x < 0.0)
        {
            _216 = in.m_132.w;
        }
        else
        {
            _216 = in.m_132.z;
        }
        _218 = _216;
    }
    float2 _160 = (abs(_118) - _111) + float2(_218);
    float _174 = (length(fast::max(_160, float2(0.0))) + fast::min(fast::max(_160.x, _160.y), 0.0)) - _218;
    float _177 = fwidth(_174);
    float _183 = fast::clamp(0.5 - (_93 / fast::max(_97, 9.9999997473787516355514526367188e-05)), 0.0, 1.0) * fast::clamp(0.5 - (_174 / fast::max(_177, 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
    if (_183 <= 0.0)
    {
        discard_fragment();
    }
    out.m_190 = float4(in.m_191.xyz, in.m_191.w * _183);
    return out;
}

