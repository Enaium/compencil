#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

struct main0_out
{
    float4 m_256 [[color(0)]];
};

struct main0_in
{
    float2 m_11 [[user(locn0)]];
    float4 m_15 [[user(locn1), flat]];
    float4 m_35 [[user(locn2), flat]];
    float4 m_257 [[user(locn3), flat]];
    float4 m_153 [[user(locn4), flat]];
    float4 m_200 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _46 [[texture(0)]], sampler _46Smplr [[sampler(0)]])
{
    main0_out out = {};
    float2 _41 = mix(in.m_35.xy, in.m_35.zw, fast::clamp((in.m_11 - in.m_15.xy) / fast::max(in.m_15.zw - in.m_15.xy, float2(9.9999997473787516355514526367188e-05)), float2(0.0), float2(1.0)));
    float2 _55 = float2(1.0) / float2(int2(_46.get_width(), _46.get_height()));
    float4 _60 = _46.sample(_46Smplr, _41);
    float _69 = _55.x;
    float2 _70 = float2(_69, 0.0);
    float4 _72 = _46.sample(_46Smplr, (_41 + _70));
    float4 _83 = _46.sample(_46Smplr, (_41 - _70));
    float _91 = _55.y;
    float2 _92 = float2(0.0, _91);
    float4 _94 = _46.sample(_46Smplr, (_41 + _92));
    float4 _104 = _46.sample(_46Smplr, (_41 - _92));
    float4 _112 = _46.sample(_46Smplr, (_41 + _55));
    float4 _121 = _46.sample(_46Smplr, (_41 - _55));
    float4 _134 = _46.sample(_46Smplr, (_41 + float2(_69, -_91)));
    float4 _147 = _46.sample(_46Smplr, (_41 + float2(-_69, _91)));
    float4 _150 = ((((((((_60 * 0.2270270287990570068359375) + (_72 * 0.125)) + (_83 * 0.125)) + (_94 * 0.125)) + (_104 * 0.125)) + (_112 * 0.0625)) + (_121 * 0.0625)) + (_134 * 0.0625)) + (_147 * 0.0625);
    bool _160 = in.m_153.z > in.m_153.x;
    bool _169;
    if (_160)
    {
        _169 = in.m_153.w > in.m_153.y;
    }
    else
    {
        _169 = _160;
    }
    float _292;
    if (_169)
    {
        float2 _179 = (in.m_153.zw - in.m_153.xy) * 0.5;
        float2 _186 = in.m_11 - (in.m_153.xy + _179);
        float _291;
        if (_186.y < 0.0)
        {
            float _290;
            if (_186.x < 0.0)
            {
                _290 = in.m_200.x;
            }
            else
            {
                _290 = in.m_200.y;
            }
            _291 = _290;
        }
        else
        {
            float _289;
            if (_186.x < 0.0)
            {
                _289 = in.m_200.w;
            }
            else
            {
                _289 = in.m_200.z;
            }
            _291 = _289;
        }
        float2 _228 = (abs(_186) - _179) + float2(_291);
        float _242 = (length(fast::max(_228, float2(0.0))) + fast::min(fast::max(_228.x, _228.y), 0.0)) - _291;
        _292 = fast::clamp(0.5 - (_242 / fast::max(fwidth(_242), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
    }
    else
    {
        _292 = 1.0;
    }
    if (_292 <= 0.0)
    {
        discard_fragment();
    }
    out.m_256 = float4(in.m_257.xyz * _150.xyz, (in.m_257.w * _150.w) * _292);
    return out;
}

