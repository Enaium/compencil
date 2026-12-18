#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_239 [[color(0)]];
};

struct main0_in
{
    float2 m_104 [[user(locn0)]];
    float4 m_105 [[user(locn1), flat]];
    float4 m_106 [[user(locn2), flat]];
    float4 m_240 [[user(locn3), flat]];
    float4 m_154 [[user(locn4), flat]];
    float4 m_181 [[user(locn5), flat]];
    float4 m_98 [[user(locn6), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]])
{
    main0_out out = {};
    float2 _266 = (in.m_105.zw - in.m_105.xy) * 0.5;
    float2 _272 = in.m_104 - (in.m_105.xy + _266);
    float _417;
    if (_272.y < 0.0)
    {
        float _416;
        if (_272.x < 0.0)
        {
            _416 = in.m_106.x;
        }
        else
        {
            _416 = in.m_106.y;
        }
        _417 = _416;
    }
    else
    {
        float _415;
        if (_272.x < 0.0)
        {
            _415 = in.m_106.w;
        }
        else
        {
            _415 = in.m_106.z;
        }
        _417 = _415;
    }
    float2 _308 = (abs(_272) - _266) + float2(_417);
    float _321 = (length(fast::max(_308, float2(0.0))) + fast::min(fast::max(_308.x, _308.y), 0.0)) - _417;
    float _118 = -in.m_98.x;
    float4 _122 = in.m_105 + float4(in.m_98.x, in.m_98.x, _118, _118);
    float4 _128 = fast::max(in.m_106 - float4(in.m_98.x), float4(0.0));
    float2 _334 = _122.xy;
    float2 _336 = (_122.zw - _334) * 0.5;
    float2 _342 = in.m_104 - (_334 + _336);
    float _420;
    if (_342.y < 0.0)
    {
        float _419;
        if (_342.x < 0.0)
        {
            _419 = _128.x;
        }
        else
        {
            _419 = _128.y;
        }
        _420 = _419;
    }
    else
    {
        float _418;
        if (_342.x < 0.0)
        {
            _418 = _128.w;
        }
        else
        {
            _418 = _128.z;
        }
        _420 = _418;
    }
    float2 _378 = (abs(_342) - _336) + float2(_420);
    float _136 = fwidth(_321);
    float _138 = fast::max(_136, 9.9999997473787516355514526367188e-05);
    float2 _160 = (in.m_154.zw - in.m_154.xy) * 0.5;
    float2 _167 = in.m_104 - (in.m_154.xy + _160);
    float _423;
    if (_167.y < 0.0)
    {
        float _422;
        if (_167.x < 0.0)
        {
            _422 = in.m_181.x;
        }
        else
        {
            _422 = in.m_181.y;
        }
        _423 = _422;
    }
    else
    {
        float _421;
        if (_167.x < 0.0)
        {
            _421 = in.m_181.w;
        }
        else
        {
            _421 = in.m_181.z;
        }
        _423 = _421;
    }
    float2 _209 = (abs(_167) - _160) + float2(_423);
    float _223 = (length(fast::max(_209, float2(0.0))) + fast::min(fast::max(_209.x, _209.y), 0.0)) - _423;
    float _227 = fwidth(_223);
    float _232 = fast::min(fast::clamp(0.5 - (_321 / _138), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_378, float2(0.0))) + fast::min(fast::max(_378.x, _378.y), 0.0)) - _420) / _138), 0.0, 1.0)), fast::clamp(0.5 - (_223 / fast::max(_227, 9.9999997473787516355514526367188e-05)), 0.0, 1.0));
    if (_232 <= 0.0)
    {
        discard_fragment();
    }
    out.m_239 = float4(in.m_240.xyz, in.m_240.w * _232);
    return out;
}

