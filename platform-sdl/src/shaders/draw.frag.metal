#pragma clang diagnostic ignored "-Wmissing-prototypes"

#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

// Implementation of the GLSL mod() function, which is slightly different than Metal fmod()
template<typename Tx, typename Ty>
inline Tx mod(Tx x, Ty y)
{
    return x - y * floor(x / y);
}

// Implementation of signed integer mod accurate to SPIR-V specification
template<typename Tx, typename Ty>
inline Tx spvSMod(Tx x, Ty y)
{
    Tx remainder = x - y * (x / y);
    return select(Tx(remainder + y), remainder, remainder == 0 || (x >= 0) == (y >= 0));
}

constant bool _21290 = {};

struct main0_out
{
    float4 m_1281 [[color(0)]];
};

struct main0_in
{
    float2 m_303 [[user(locn0)]];
    int m_474 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _84 [[texture(0)]], texture2d<float> _973 [[texture(1)]], sampler _84Smplr [[sampler(0)]], sampler _973Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1918 = int2(_84.get_width(), _84.get_height());
        int _1919 = _1918.x;
        uint4 _1933 = uint4((_84.read(uint2(int2(spvSMod(in.m_474, _1919), in.m_474 / _1919)), 0) * 255.0) + float4(0.5));
        int _1192 = int(((_1933.x | (_1933.y << 8u)) | (_1933.z << 16u)) | (_1933.w << 24u));
        bool _1194 = _1192 == 0;
        bool _1203;
        if (_1194)
        {
            int _1198 = in.m_474 + 1;
            int2 _1959 = int2(_84.get_width(), _84.get_height());
            int _1960 = _1959.x;
            uint4 _1974 = uint4((_84.read(uint2(int2(spvSMod(_1198, _1960), _1198 / _1960)), 0) * 255.0) + float4(0.5));
            _1203 = int(((_1974.x | (_1974.y << 8u)) | (_1974.z << 16u)) | (_1974.w << 24u)) == 0;
        }
        else
        {
            _1203 = _1194;
        }
        if (_1203)
        {
            int _1208 = in.m_474 + 2;
            int2 _2000 = int2(_84.get_width(), _84.get_height());
            int _2001 = _2000.x;
            uint4 _2015 = uint4((_84.read(uint2(int2(spvSMod(_1208, _2001), _1208 / _2001)), 0) * 255.0) + float4(0.5));
            int _1211 = int(((_2015.x | (_2015.y << 8u)) | (_2015.z << 16u)) | (_2015.w << 24u));
            int2 _2041 = int2(_84.get_width(), _84.get_height());
            int _2042 = _2041.x;
            uint4 _2056 = uint4((_84.read(uint2(int2(spvSMod(_1211, _2042), _1211 / _2042)), 0) * 255.0) + float4(0.5));
            if (int(((_2056.x | (_2056.y << 8u)) | (_2056.z << 16u)) | (_2056.w << 24u)) == 0)
            {
                int _1221 = in.m_474 + 10;
                int2 _2112 = int2(_84.get_width(), _84.get_height());
                int _2113 = _2112.x;
                uint4 _2127 = uint4((_84.read(uint2(int2(spvSMod(_1221, _2113), _1221 / _2113)), 0) * 255.0) + float4(0.5));
                int _2078 = in.m_474 + 11;
                int2 _2159 = int2(_84.get_width(), _84.get_height());
                int _2160 = _2159.x;
                uint4 _2174 = uint4((_84.read(uint2(int2(spvSMod(_2078, _2160), _2078 / _2160)), 0) * 255.0) + float4(0.5));
                int _2064 = in.m_474 + 12;
                int2 _2216 = int2(_84.get_width(), _84.get_height());
                int _2217 = _2216.x;
                uint4 _2231 = uint4((_84.read(uint2(int2(spvSMod(_2064, _2217), _2064 / _2217)), 0) * 255.0) + float4(0.5));
                int _2182 = in.m_474 + 13;
                int2 _2263 = int2(_84.get_width(), _84.get_height());
                int _2264 = _2263.x;
                uint4 _2278 = uint4((_84.read(uint2(int2(spvSMod(_2182, _2264), _2182 / _2264)), 0) * 255.0) + float4(0.5));
                float4 _2070 = float4(as_type<float>(((_2127.x | (_2127.y << 8u)) | (_2127.z << 16u)) | (_2127.w << 24u)), as_type<float>(((_2174.x | (_2174.y << 8u)) | (_2174.z << 16u)) | (_2174.w << 24u)), as_type<float>(((_2231.x | (_2231.y << 8u)) | (_2231.z << 16u)) | (_2231.w << 24u)), as_type<float>(((_2278.x | (_2278.y << 8u)) | (_2278.z << 16u)) | (_2278.w << 24u)));
                int _1226 = in.m_474 + 4;
                int2 _2341 = int2(_84.get_width(), _84.get_height());
                int _2342 = _2341.x;
                uint4 _2356 = uint4((_84.read(uint2(int2(spvSMod(_1226, _2342), _1226 / _2342)), 0) * 255.0) + float4(0.5));
                int _2307 = in.m_474 + 5;
                int2 _2388 = int2(_84.get_width(), _84.get_height());
                int _2389 = _2388.x;
                uint4 _2403 = uint4((_84.read(uint2(int2(spvSMod(_2307, _2389), _2307 / _2389)), 0) * 255.0) + float4(0.5));
                int _2290 = in.m_474 + 6;
                int2 _2445 = int2(_84.get_width(), _84.get_height());
                int _2446 = _2445.x;
                uint4 _2460 = uint4((_84.read(uint2(int2(spvSMod(_2290, _2446), _2290 / _2446)), 0) * 255.0) + float4(0.5));
                int _2411 = in.m_474 + 7;
                int2 _2492 = int2(_84.get_width(), _84.get_height());
                int _2493 = _2492.x;
                uint4 _2507 = uint4((_84.read(uint2(int2(spvSMod(_2411, _2493), _2411 / _2493)), 0) * 255.0) + float4(0.5));
                int _2297 = in.m_474 + 8;
                int2 _2549 = int2(_84.get_width(), _84.get_height());
                int _2550 = _2549.x;
                uint4 _2564 = uint4((_84.read(uint2(int2(spvSMod(_2297, _2550), _2297 / _2550)), 0) * 255.0) + float4(0.5));
                int _2515 = in.m_474 + 9;
                int2 _2596 = int2(_84.get_width(), _84.get_height());
                int _2597 = _2596.x;
                uint4 _2611 = uint4((_84.read(uint2(int2(spvSMod(_2515, _2597), _2515 / _2597)), 0) * 255.0) + float4(0.5));
                float2 _2299 = ((float2(as_type<float>(((_2356.x | (_2356.y << 8u)) | (_2356.z << 16u)) | (_2356.w << 24u)), as_type<float>(((_2403.x | (_2403.y << 8u)) | (_2403.z << 16u)) | (_2403.w << 24u))) * in.m_303.x) + (float2(as_type<float>(((_2460.x | (_2460.y << 8u)) | (_2460.z << 16u)) | (_2460.w << 24u)), as_type<float>(((_2507.x | (_2507.y << 8u)) | (_2507.z << 16u)) | (_2507.w << 24u))) * in.m_303.y)) + float2(as_type<float>(((_2564.x | (_2564.y << 8u)) | (_2564.z << 16u)) | (_2564.w << 24u)), as_type<float>(((_2611.x | (_2611.y << 8u)) | (_2611.z << 16u)) | (_2611.w << 24u)));
                bool _1235 = all(_2299 >= _2070.xy);
                bool _1243;
                if (_1235)
                {
                    _1243 = all(_2299 < _2070.zw);
                }
                else
                {
                    _1243 = _1235;
                }
                if (_1243)
                {
                    int _1248 = _1211 + 1;
                    int2 _2625 = int2(_84.get_width(), _84.get_height());
                    int _2626 = _2625.x;
                    float4 _2619 = float4(uint4((_84.read(uint2(int2(spvSMod(_1248, _2626), _1248 / _2626)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _1265 = fast::clamp(fast::min(_2299 - _2070.xy, _2070.zw - _2299) + float2(0.5), float2(0.0), float2(1.0));
                    int _1267 = in.m_474 + 3;
                    int2 _2672 = int2(_84.get_width(), _84.get_height());
                    int _2673 = _2672.x;
                    uint4 _2687 = uint4((_84.read(uint2(int2(spvSMod(_1267, _2673), _1267 / _2673)), 0) * 255.0) + float4(0.5));
                    _2619.w = _2619.w * ((as_type<float>(((_2687.x | (_2687.y << 8u)) | (_2687.z << 16u)) | (_2687.w << 24u)) * _1265.x) * _1265.y);
                    out.m_1281 = _2619;
                    break;
                }
                discard_fragment();
            }
        }
        int _1287 = in.m_474 + 10;
        if (_1192 == 2)
        {
            int _1294 = in.m_474 + 4;
            int2 _2750 = int2(_84.get_width(), _84.get_height());
            int _2751 = _2750.x;
            uint4 _2765 = uint4((_84.read(uint2(int2(spvSMod(_1294, _2751), _1294 / _2751)), 0) * 255.0) + float4(0.5));
            int _2716 = in.m_474 + 5;
            int2 _2797 = int2(_84.get_width(), _84.get_height());
            int _2798 = _2797.x;
            uint4 _2812 = uint4((_84.read(uint2(int2(spvSMod(_2716, _2798), _2716 / _2798)), 0) * 255.0) + float4(0.5));
            int _2699 = in.m_474 + 6;
            int2 _2854 = int2(_84.get_width(), _84.get_height());
            int _2855 = _2854.x;
            uint4 _2869 = uint4((_84.read(uint2(int2(spvSMod(_2699, _2855), _2699 / _2855)), 0) * 255.0) + float4(0.5));
            int _2820 = in.m_474 + 7;
            int2 _2901 = int2(_84.get_width(), _84.get_height());
            int _2902 = _2901.x;
            uint4 _2916 = uint4((_84.read(uint2(int2(spvSMod(_2820, _2902), _2820 / _2902)), 0) * 255.0) + float4(0.5));
            int _2706 = in.m_474 + 8;
            int2 _2958 = int2(_84.get_width(), _84.get_height());
            int _2959 = _2958.x;
            uint4 _2973 = uint4((_84.read(uint2(int2(spvSMod(_2706, _2959), _2706 / _2959)), 0) * 255.0) + float4(0.5));
            int _2924 = in.m_474 + 9;
            int2 _3005 = int2(_84.get_width(), _84.get_height());
            int _3006 = _3005.x;
            uint4 _3020 = uint4((_84.read(uint2(int2(spvSMod(_2924, _3006), _2924 / _3006)), 0) * 255.0) + float4(0.5));
            float2 _2708 = ((float2(as_type<float>(((_2765.x | (_2765.y << 8u)) | (_2765.z << 16u)) | (_2765.w << 24u)), as_type<float>(((_2812.x | (_2812.y << 8u)) | (_2812.z << 16u)) | (_2812.w << 24u))) * in.m_303.x) + (float2(as_type<float>(((_2869.x | (_2869.y << 8u)) | (_2869.z << 16u)) | (_2869.w << 24u)), as_type<float>(((_2916.x | (_2916.y << 8u)) | (_2916.z << 16u)) | (_2916.w << 24u))) * in.m_303.y)) + float2(as_type<float>(((_2973.x | (_2973.y << 8u)) | (_2973.z << 16u)) | (_2973.w << 24u)), as_type<float>(((_3020.x | (_3020.y << 8u)) | (_3020.z << 16u)) | (_3020.w << 24u)));
            int2 _3076 = int2(_84.get_width(), _84.get_height());
            int _3077 = _3076.x;
            uint4 _3091 = uint4((_84.read(uint2(int2(spvSMod(_1287, _3077), _1287 / _3077)), 0) * 255.0) + float4(0.5));
            int _3042 = in.m_474 + 11;
            int2 _3123 = int2(_84.get_width(), _84.get_height());
            int _3124 = _3123.x;
            uint4 _3138 = uint4((_84.read(uint2(int2(spvSMod(_3042, _3124), _3042 / _3124)), 0) * 255.0) + float4(0.5));
            int _3028 = in.m_474 + 12;
            int2 _3180 = int2(_84.get_width(), _84.get_height());
            int _3181 = _3180.x;
            uint4 _3195 = uint4((_84.read(uint2(int2(spvSMod(_3028, _3181), _3028 / _3181)), 0) * 255.0) + float4(0.5));
            int _3146 = in.m_474 + 13;
            int2 _3227 = int2(_84.get_width(), _84.get_height());
            int _3228 = _3227.x;
            uint4 _3242 = uint4((_84.read(uint2(int2(spvSMod(_3146, _3228), _3146 / _3228)), 0) * 255.0) + float4(0.5));
            float4 _3034 = float4(as_type<float>(((_3091.x | (_3091.y << 8u)) | (_3091.z << 16u)) | (_3091.w << 24u)), as_type<float>(((_3138.x | (_3138.y << 8u)) | (_3138.z << 16u)) | (_3138.w << 24u)), as_type<float>(((_3195.x | (_3195.y << 8u)) | (_3195.z << 16u)) | (_3195.w << 24u)), as_type<float>(((_3242.x | (_3242.y << 8u)) | (_3242.z << 16u)) | (_3242.w << 24u)));
            int _1305 = in.m_474 + 14;
            int2 _3298 = int2(_84.get_width(), _84.get_height());
            int _3299 = _3298.x;
            uint4 _3313 = uint4((_84.read(uint2(int2(spvSMod(_1305, _3299), _1305 / _3299)), 0) * 255.0) + float4(0.5));
            float _3272 = as_type<float>(((_3313.x | (_3313.y << 8u)) | (_3313.z << 16u)) | (_3313.w << 24u));
            int _3264 = in.m_474 + 15;
            int2 _3345 = int2(_84.get_width(), _84.get_height());
            int _3346 = _3345.x;
            uint4 _3360 = uint4((_84.read(uint2(int2(spvSMod(_3264, _3346), _3264 / _3346)), 0) * 255.0) + float4(0.5));
            float _3319 = as_type<float>(((_3360.x | (_3360.y << 8u)) | (_3360.z << 16u)) | (_3360.w << 24u));
            int _3250 = in.m_474 + 16;
            int2 _3402 = int2(_84.get_width(), _84.get_height());
            int _3403 = _3402.x;
            uint4 _3417 = uint4((_84.read(uint2(int2(spvSMod(_3250, _3403), _3250 / _3403)), 0) * 255.0) + float4(0.5));
            float _3376 = as_type<float>(((_3417.x | (_3417.y << 8u)) | (_3417.z << 16u)) | (_3417.w << 24u));
            int _3368 = in.m_474 + 17;
            int2 _3449 = int2(_84.get_width(), _84.get_height());
            int _3450 = _3449.x;
            uint4 _3464 = uint4((_84.read(uint2(int2(spvSMod(_3368, _3450), _3368 / _3450)), 0) * 255.0) + float4(0.5));
            float _3423 = as_type<float>(((_3464.x | (_3464.y << 8u)) | (_3464.z << 16u)) | (_3464.w << 24u));
            int _1310 = in.m_474 + 18;
            int2 _3496 = int2(_84.get_width(), _84.get_height());
            int _3497 = _3496.x;
            uint4 _3511 = uint4((_84.read(uint2(int2(spvSMod(_1310, _3497), _1310 / _3497)), 0) * 255.0) + float4(0.5));
            float _1313 = fast::max(as_type<float>(((_3511.x | (_3511.y << 8u)) | (_3511.z << 16u)) | (_3511.w << 24u)), 0.0);
            float2 _3526 = (_3034.zw - _3034.xy) * 0.5;
            float2 _3532 = _2708 - (_3034.xy + _3526);
            float _21573;
            if (_3532.y < 0.0)
            {
                _21573 = (_3532.x < 0.0) ? _3272 : _3319;
            }
            else
            {
                _21573 = (_3532.x < 0.0) ? _3423 : _3376;
            }
            float2 _3568 = (abs(_3532) - _3526) + float2(_21573);
            float _3581 = (length(fast::max(_3568, float2(0.0))) + fast::min(fast::max(_3568.x, _3568.y), 0.0)) - _21573;
            float _1326 = -_1313;
            float4 _1330 = _3034 + float4(_1313, _1313, _1326, _1326);
            float4 _1336 = fast::max(float4(_3272, _3319, _3376, _3423) - float4(_1313), float4(0.0));
            float2 _3594 = _1330.xy;
            float2 _3596 = (_1330.zw - _3594) * 0.5;
            float2 _3602 = _2708 - (_3594 + _3596);
            float _21576;
            if (_3602.y < 0.0)
            {
                float _21575;
                if (_3602.x < 0.0)
                {
                    _21575 = _1336.x;
                }
                else
                {
                    _21575 = _1336.y;
                }
                _21576 = _21575;
            }
            else
            {
                float _21574;
                if (_3602.x < 0.0)
                {
                    _21574 = _1336.w;
                }
                else
                {
                    _21574 = _1336.z;
                }
                _21576 = _21574;
            }
            float2 _3638 = (abs(_3602) - _3596) + float2(_21576);
            float _1344 = fwidth(_3581);
            float _1345 = fast::max(_1344, 9.9999997473787516355514526367188e-05);
            float _21775 = (_1313 <= 0.0) ? 0.0 : (fast::clamp(0.5 - (_3581 / _1345), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_3638, float2(0.0))) + fast::min(fast::max(_3638.x, _3638.y), 0.0)) - _21576) / _1345), 0.0, 1.0)));
            if (_21775 <= 0.0)
            {
                discard_fragment();
            }
            float _21653;
            do
            {
                int _3663 = in.m_474 + 1;
                int2 _3724 = int2(_84.get_width(), _84.get_height());
                int _3725 = _3724.x;
                uint4 _3739 = uint4((_84.read(uint2(int2(spvSMod(_3663, _3725), _3663 / _3725)), 0) * 255.0) + float4(0.5));
                if (int(((_3739.x | (_3739.y << 8u)) | (_3739.z << 16u)) | (_3739.w << 24u)) == 0)
                {
                    _21653 = 1.0;
                    break;
                }
                float _21579;
                _21579 = 0.0;
                bool _21606;
                float _21730;
                bool _21609;
                for (int _21578 = 0; _21578 < 4; _21609 = _21606, _21579 = _21730, _21578++)
                {
                    float2 _3686 = in.m_303 + ((float2(float(_21578 & 1), float(_21578 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _3915 = int2(_84.get_width(), _84.get_height());
                        int _3916 = _3915.x;
                        uint4 _3930 = uint4((_84.read(uint2(int2(spvSMod(_3663, _3916), _3663 / _3916)), 0) * 255.0) + float4(0.5));
                        int _3768 = int(((_3930.x | (_3930.y << 8u)) | (_3930.z << 16u)) | (_3930.w << 24u));
                        bool _21596;
                        bool _21607;
                        int _21580 = _3768;
                        for (;;)
                        {
                            if (_21580 != 0)
                            {
                                int _3775 = _21580 + 2;
                                int2 _3993 = int2(_84.get_width(), _84.get_height());
                                int _3994 = _3993.x;
                                uint4 _4008 = uint4((_84.read(uint2(int2(spvSMod(_3775, _3994), _3775 / _3994)), 0) * 255.0) + float4(0.5));
                                int _3959 = _21580 + 3;
                                int2 _4040 = int2(_84.get_width(), _84.get_height());
                                int _4041 = _4040.x;
                                uint4 _4055 = uint4((_84.read(uint2(int2(spvSMod(_3959, _4041), _3959 / _4041)), 0) * 255.0) + float4(0.5));
                                int _3942 = _21580 + 4;
                                int2 _4097 = int2(_84.get_width(), _84.get_height());
                                int _4098 = _4097.x;
                                uint4 _4112 = uint4((_84.read(uint2(int2(spvSMod(_3942, _4098), _3942 / _4098)), 0) * 255.0) + float4(0.5));
                                int _4063 = _21580 + 5;
                                int2 _4144 = int2(_84.get_width(), _84.get_height());
                                int _4145 = _4144.x;
                                uint4 _4159 = uint4((_84.read(uint2(int2(spvSMod(_4063, _4145), _4063 / _4145)), 0) * 255.0) + float4(0.5));
                                int _3949 = _21580 + 6;
                                int2 _4201 = int2(_84.get_width(), _84.get_height());
                                int _4202 = _4201.x;
                                uint4 _4216 = uint4((_84.read(uint2(int2(spvSMod(_3949, _4202), _3949 / _4202)), 0) * 255.0) + float4(0.5));
                                int _4167 = _21580 + 7;
                                int2 _4248 = int2(_84.get_width(), _84.get_height());
                                int _4249 = _4248.x;
                                uint4 _4263 = uint4((_84.read(uint2(int2(spvSMod(_4167, _4249), _4167 / _4249)), 0) * 255.0) + float4(0.5));
                                float2 _3951 = ((float2(as_type<float>(((_4008.x | (_4008.y << 8u)) | (_4008.z << 16u)) | (_4008.w << 24u)), as_type<float>(((_4055.x | (_4055.y << 8u)) | (_4055.z << 16u)) | (_4055.w << 24u))) * _3686.x) + (float2(as_type<float>(((_4112.x | (_4112.y << 8u)) | (_4112.z << 16u)) | (_4112.w << 24u)), as_type<float>(((_4159.x | (_4159.y << 8u)) | (_4159.z << 16u)) | (_4159.w << 24u))) * _3686.y)) + float2(as_type<float>(((_4216.x | (_4216.y << 8u)) | (_4216.z << 16u)) | (_4216.w << 24u)), as_type<float>(((_4263.x | (_4263.y << 8u)) | (_4263.z << 16u)) | (_4263.w << 24u)));
                                int _3779 = _21580 + 1;
                                int2 _4289 = int2(_84.get_width(), _84.get_height());
                                int _4290 = _4289.x;
                                uint4 _4304 = uint4((_84.read(uint2(int2(spvSMod(_3779, _4290), _3779 / _4290)), 0) * 255.0) + float4(0.5));
                                if (int(((_4304.x | (_4304.y << 8u)) | (_4304.z << 16u)) | (_4304.w << 24u)) == 1)
                                {
                                    int _3785 = _21580 + 9;
                                    int2 _4330 = int2(_84.get_width(), _84.get_height());
                                    int _4331 = _4330.x;
                                    uint4 _4345 = uint4((_84.read(uint2(int2(spvSMod(_3785, _4331), _3785 / _4331)), 0) * 255.0) + float4(0.5));
                                    int _3787 = int(((_4345.x | (_4345.y << 8u)) | (_4345.z << 16u)) | (_4345.w << 24u));
                                    int _3789 = _21580 + 10;
                                    int _21587;
                                    _21587 = 0;
                                    int _21733;
                                    for (int _21585 = _3789; _21585 < (_3789 + (_3787 * 4)); _21587 = _21733, _21585 += 4)
                                    {
                                        int2 _4401 = int2(_84.get_width(), _84.get_height());
                                        int _4402 = _4401.x;
                                        uint4 _4416 = uint4((_84.read(uint2(int2(spvSMod(_21585, _4402), _21585 / _4402)), 0) * 255.0) + float4(0.5));
                                        float _4375 = as_type<float>(((_4416.x | (_4416.y << 8u)) | (_4416.z << 16u)) | (_4416.w << 24u));
                                        int _4367 = _21585 + 1;
                                        int2 _4448 = int2(_84.get_width(), _84.get_height());
                                        int _4449 = _4448.x;
                                        uint4 _4463 = uint4((_84.read(uint2(int2(spvSMod(_4367, _4449), _4367 / _4449)), 0) * 255.0) + float4(0.5));
                                        float _4422 = as_type<float>(((_4463.x | (_4463.y << 8u)) | (_4463.z << 16u)) | (_4463.w << 24u));
                                        int _4353 = _21585 + 2;
                                        int2 _4505 = int2(_84.get_width(), _84.get_height());
                                        int _4506 = _4505.x;
                                        uint4 _4520 = uint4((_84.read(uint2(int2(spvSMod(_4353, _4506), _4353 / _4506)), 0) * 255.0) + float4(0.5));
                                        int _4471 = _21585 + 3;
                                        int2 _4552 = int2(_84.get_width(), _84.get_height());
                                        int _4553 = _4552.x;
                                        uint4 _4567 = uint4((_84.read(uint2(int2(spvSMod(_4471, _4553), _4471 / _4553)), 0) * 255.0) + float4(0.5));
                                        float _4526 = as_type<float>(((_4567.x | (_4567.y << 8u)) | (_4567.z << 16u)) | (_4567.w << 24u));
                                        bool _3812 = (_4422 <= _3951.y) != (_4526 <= _3951.y);
                                        bool _3838;
                                        if (_3812)
                                        {
                                            _3838 = (_4375 + (((_3951.y - _4422) * (as_type<float>(((_4520.x | (_4520.y << 8u)) | (_4520.z << 16u)) | (_4520.w << 24u)) - _4375)) / (_4526 - _4422))) > _3951.x;
                                        }
                                        else
                                        {
                                            _3838 = _3812;
                                        }
                                        if (_3838)
                                        {
                                            _21733 = _21587 + ((_4526 > _4422) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _21733 = _21587;
                                        }
                                    }
                                    int _3854 = _21580 + 8;
                                    int2 _4593 = int2(_84.get_width(), _84.get_height());
                                    int _4594 = _4593.x;
                                    uint4 _4608 = uint4((_84.read(uint2(int2(spvSMod(_3854, _4594), _3854 / _4594)), 0) * 255.0) + float4(0.5));
                                    bool _21588;
                                    if ((((_4608.x | (_4608.y << 8u)) | (_4608.z << 16u)) | (_4608.w << 24u)) == 0u)
                                    {
                                        _21588 = _21587 == 0;
                                    }
                                    else
                                    {
                                        _21588 = (_21587 & 1) == 0;
                                    }
                                    if (_21588)
                                    {
                                        _21607 = false;
                                        _21596 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _3870 = _21580 + 8;
                                    int2 _4664 = int2(_84.get_width(), _84.get_height());
                                    int _4665 = _4664.x;
                                    uint4 _4679 = uint4((_84.read(uint2(int2(spvSMod(_3870, _4665), _3870 / _4665)), 0) * 255.0) + float4(0.5));
                                    int _4630 = _21580 + 9;
                                    int2 _4711 = int2(_84.get_width(), _84.get_height());
                                    int _4712 = _4711.x;
                                    uint4 _4726 = uint4((_84.read(uint2(int2(spvSMod(_4630, _4712), _4630 / _4712)), 0) * 255.0) + float4(0.5));
                                    int _4616 = _21580 + 10;
                                    int2 _4768 = int2(_84.get_width(), _84.get_height());
                                    int _4769 = _4768.x;
                                    uint4 _4783 = uint4((_84.read(uint2(int2(spvSMod(_4616, _4769), _4616 / _4769)), 0) * 255.0) + float4(0.5));
                                    int _4734 = _21580 + 11;
                                    int2 _4815 = int2(_84.get_width(), _84.get_height());
                                    int _4816 = _4815.x;
                                    uint4 _4830 = uint4((_84.read(uint2(int2(spvSMod(_4734, _4816), _4734 / _4816)), 0) * 255.0) + float4(0.5));
                                    float4 _4622 = float4(as_type<float>(((_4679.x | (_4679.y << 8u)) | (_4679.z << 16u)) | (_4679.w << 24u)), as_type<float>(((_4726.x | (_4726.y << 8u)) | (_4726.z << 16u)) | (_4726.w << 24u)), as_type<float>(((_4783.x | (_4783.y << 8u)) | (_4783.z << 16u)) | (_4783.w << 24u)), as_type<float>(((_4830.x | (_4830.y << 8u)) | (_4830.z << 16u)) | (_4830.w << 24u)));
                                    int _3873 = _21580 + 12;
                                    int2 _4886 = int2(_84.get_width(), _84.get_height());
                                    int _4887 = _4886.x;
                                    uint4 _4901 = uint4((_84.read(uint2(int2(spvSMod(_3873, _4887), _3873 / _4887)), 0) * 255.0) + float4(0.5));
                                    int _4852 = _21580 + 13;
                                    int2 _4933 = int2(_84.get_width(), _84.get_height());
                                    int _4934 = _4933.x;
                                    uint4 _4948 = uint4((_84.read(uint2(int2(spvSMod(_4852, _4934), _4852 / _4934)), 0) * 255.0) + float4(0.5));
                                    int _4838 = _21580 + 14;
                                    int2 _4990 = int2(_84.get_width(), _84.get_height());
                                    int _4991 = _4990.x;
                                    uint4 _5005 = uint4((_84.read(uint2(int2(spvSMod(_4838, _4991), _4838 / _4991)), 0) * 255.0) + float4(0.5));
                                    int _4956 = _21580 + 15;
                                    int2 _5037 = int2(_84.get_width(), _84.get_height());
                                    int _5038 = _5037.x;
                                    uint4 _5052 = uint4((_84.read(uint2(int2(spvSMod(_4956, _5038), _4956 / _5038)), 0) * 255.0) + float4(0.5));
                                    bool _21584;
                                    do
                                    {
                                        bool _5069 = any(_3951 < _4622.xy);
                                        bool _5078;
                                        if (!_5069)
                                        {
                                            _5078 = any(_3951 >= _4622.zw);
                                        }
                                        else
                                        {
                                            _5078 = _5069;
                                        }
                                        if (_5078)
                                        {
                                            _21584 = false;
                                            break;
                                        }
                                        float2 _5086 = (_4622.zw - _4622.xy) * 0.5;
                                        float2 _5092 = _3951 - (_4622.xy + _5086);
                                        float _21583;
                                        if (_5092.y < 0.0)
                                        {
                                            _21583 = (_5092.x < 0.0) ? as_type<float>(((_4901.x | (_4901.y << 8u)) | (_4901.z << 16u)) | (_4901.w << 24u)) : as_type<float>(((_4948.x | (_4948.y << 8u)) | (_4948.z << 16u)) | (_4948.w << 24u));
                                        }
                                        else
                                        {
                                            _21583 = (_5092.x < 0.0) ? as_type<float>(((_5052.x | (_5052.y << 8u)) | (_5052.z << 16u)) | (_5052.w << 24u)) : as_type<float>(((_5005.x | (_5005.y << 8u)) | (_5005.z << 16u)) | (_5005.w << 24u));
                                        }
                                        float2 _5130 = fast::max((abs(_5092) - _5086) + float2(_21583), float2(0.0));
                                        _21584 = dot(_5130, _5130) <= (_21583 * _21583);
                                        break;
                                    } while(false);
                                    if (!_21584)
                                    {
                                        _21607 = false;
                                        _21596 = true;
                                        break;
                                    }
                                }
                                int2 _5165 = int2(_84.get_width(), _84.get_height());
                                int _5166 = _5165.x;
                                uint4 _5180 = uint4((_84.read(uint2(int2(spvSMod(_21580, _5166), _21580 / _5166)), 0) * 255.0) + float4(0.5));
                                _21580 = int(((_5180.x | (_5180.y << 8u)) | (_5180.z << 16u)) | (_5180.w << 24u));
                                continue;
                            }
                            else
                            {
                                _21607 = _21609;
                                _21596 = false;
                                break;
                            }
                        }
                        if (_21596)
                        {
                            _21606 = _21607;
                            break;
                        }
                        _21606 = true;
                        break;
                    } while(false);
                    if (_21606)
                    {
                        _21730 = _21579 + 0.25;
                    }
                    else
                    {
                        _21730 = _21579;
                    }
                }
                _21653 = _21579;
                break;
            } while(false);
            float _1372 = fast::min(_21775, _21653);
            if (_1372 <= 0.0)
            {
                discard_fragment();
            }
            int _1380 = in.m_474 + 2;
            int2 _5206 = int2(_84.get_width(), _84.get_height());
            int _5207 = _5206.x;
            uint4 _5221 = uint4((_84.read(uint2(int2(spvSMod(_1380, _5207), _1380 / _5207)), 0) * 255.0) + float4(0.5));
            int _1383 = int(((_5221.x | (_5221.y << 8u)) | (_5221.z << 16u)) | (_5221.w << 24u));
            float4 _21665;
            do
            {
                int2 _5423 = int2(_84.get_width(), _84.get_height());
                int _5424 = _5423.x;
                uint4 _5438 = uint4((_84.read(uint2(int2(spvSMod(_1383, _5424), _1383 / _5424)), 0) * 255.0) + float4(0.5));
                int _5253 = int(((_5438.x | (_5438.y << 8u)) | (_5438.z << 16u)) | (_5438.w << 24u));
                if (_5253 == 0)
                {
                    int _5258 = _1383 + 1;
                    int2 _5452 = int2(_84.get_width(), _84.get_height());
                    int _5453 = _5452.x;
                    _21665 = float4(uint4((_84.read(uint2(int2(spvSMod(_5258, _5453), _5258 / _5453)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _5263 = _1383 + 1;
                int2 _5509 = int2(_84.get_width(), _84.get_height());
                int _5510 = _5509.x;
                uint4 _5524 = uint4((_84.read(uint2(int2(spvSMod(_5263, _5510), _5263 / _5510)), 0) * 255.0) + float4(0.5));
                int _5475 = _1383 + 2;
                int2 _5556 = int2(_84.get_width(), _84.get_height());
                int _5557 = _5556.x;
                uint4 _5571 = uint4((_84.read(uint2(int2(spvSMod(_5475, _5557), _5475 / _5557)), 0) * 255.0) + float4(0.5));
                float2 _5265 = in.m_303 - float2(as_type<float>(((_5524.x | (_5524.y << 8u)) | (_5524.z << 16u)) | (_5524.w << 24u)), as_type<float>(((_5571.x | (_5571.y << 8u)) | (_5571.z << 16u)) | (_5571.w << 24u)));
                int _5267 = _1383 + 3;
                int2 _5613 = int2(_84.get_width(), _84.get_height());
                int _5614 = _5613.x;
                uint4 _5628 = uint4((_84.read(uint2(int2(spvSMod(_5267, _5614), _5267 / _5614)), 0) * 255.0) + float4(0.5));
                float _5587 = as_type<float>(((_5628.x | (_5628.y << 8u)) | (_5628.z << 16u)) | (_5628.w << 24u));
                int _5579 = _1383 + 4;
                int2 _5660 = int2(_84.get_width(), _84.get_height());
                int _5661 = _5660.x;
                uint4 _5675 = uint4((_84.read(uint2(int2(spvSMod(_5579, _5661), _5579 / _5661)), 0) * 255.0) + float4(0.5));
                float _21654;
                if (_5253 == 1)
                {
                    _21654 = dot(_5265, float2(_5587, as_type<float>(((_5675.x | (_5675.y << 8u)) | (_5675.z << 16u)) | (_5675.w << 24u))));
                }
                else
                {
                    float _21655;
                    if (_5253 == 2)
                    {
                        _21655 = length(_5265) * _5587;
                    }
                    else
                    {
                        _21655 = fract(((precise::atan2(_5265.y, _5265.x) * 0.15915493667125701904296875) + 0.5) - _5587);
                    }
                    _21654 = _21655;
                }
                int _5299 = _1383 + 5;
                int2 _5701 = int2(_84.get_width(), _84.get_height());
                int _5702 = _5701.x;
                uint4 _5716 = uint4((_84.read(uint2(int2(spvSMod(_5299, _5702), _5299 / _5702)), 0) * 255.0) + float4(0.5));
                int _5301 = int(((_5716.x | (_5716.y << 8u)) | (_5716.z << 16u)) | (_5716.w << 24u));
                float _21656;
                if (_5301 == 1)
                {
                    _21656 = fract(_21654);
                }
                else
                {
                    _21656 = _21654;
                }
                float _21657;
                if (_5301 == 2)
                {
                    _21657 = 1.0 - abs(mod(_21656, 2.0) - 1.0);
                }
                else
                {
                    _21657 = _21656;
                }
                int _5318 = _1383 + 6;
                int2 _5742 = int2(_84.get_width(), _84.get_height());
                int _5743 = _5742.x;
                uint4 _5757 = uint4((_84.read(uint2(int2(spvSMod(_5318, _5743), _5318 / _5743)), 0) * 255.0) + float4(0.5));
                int _5320 = int(((_5757.x | (_5757.y << 8u)) | (_5757.z << 16u)) | (_5757.w << 24u));
                int _5322 = _1383 + 7;
                if (_5320 == 0)
                {
                    _21665 = float4(0.0);
                    break;
                }
                if ((_5320 == 1) || (_21657 <= 0.0))
                {
                    int _5334 = _1383 + 8;
                    int2 _5771 = int2(_84.get_width(), _84.get_height());
                    int _5772 = _5771.x;
                    _21665 = float4(uint4((_84.read(uint2(int2(spvSMod(_5334, _5772), _5334 / _5772)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_21657 >= 1.0)
                {
                    int _5344 = (_5322 + (2 * _5320)) - 1;
                    int2 _5800 = int2(_84.get_width(), _84.get_height());
                    int _5801 = _5800.x;
                    _21665 = float4(uint4((_84.read(uint2(int2(spvSMod(_5344, _5801), _5344 / _5801)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _21660;
                _21660 = _5322;
                int _21658 = 1;
                for (;;)
                {
                    bool _5352 = _21658 < (_5320 - 1);
                    bool _5360;
                    if (_5352)
                    {
                        int _5356 = _21660 + 2;
                        int2 _5847 = int2(_84.get_width(), _84.get_height());
                        int _5848 = _5847.x;
                        uint4 _5862 = uint4((_84.read(uint2(int2(spvSMod(_5356, _5848), _5356 / _5848)), 0) * 255.0) + float4(0.5));
                        _5360 = _21657 > as_type<float>(((_5862.x | (_5862.y << 8u)) | (_5862.z << 16u)) | (_5862.w << 24u));
                    }
                    else
                    {
                        _5360 = _5352;
                    }
                    if (_5360)
                    {
                        _21660 += 2;
                        _21658++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _5894 = int2(_84.get_width(), _84.get_height());
                int _5895 = _5894.x;
                uint4 _5909 = uint4((_84.read(uint2(int2(spvSMod(_21660, _5895), _21660 / _5895)), 0) * 255.0) + float4(0.5));
                float _5868 = as_type<float>(((_5909.x | (_5909.y << 8u)) | (_5909.z << 16u)) | (_5909.w << 24u));
                int _5371 = _21660 + 2;
                int2 _5941 = int2(_84.get_width(), _84.get_height());
                int _5942 = _5941.x;
                uint4 _5956 = uint4((_84.read(uint2(int2(spvSMod(_5371, _5942), _5371 / _5942)), 0) * 255.0) + float4(0.5));
                float _5915 = as_type<float>(((_5956.x | (_5956.y << 8u)) | (_5956.z << 16u)) | (_5956.w << 24u));
                int _5374 = _21660 + 1;
                int2 _5970 = int2(_84.get_width(), _84.get_height());
                int _5971 = _5970.x;
                int _5377 = _21660 + 3;
                int2 _5999 = int2(_84.get_width(), _84.get_height());
                int _6000 = _5999.x;
                float _21663;
                if (_5915 > _5868)
                {
                    _21663 = fast::clamp((_21657 - _5868) / (_5915 - _5868), 0.0, 1.0);
                }
                else
                {
                    _21663 = 0.0;
                }
                _21665 = mix(float4(uint4((_84.read(uint2(int2(spvSMod(_5374, _5971), _5374 / _5971)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_84.read(uint2(int2(spvSMod(_5377, _6000), _5377 / _6000)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21663));
                break;
            } while(false);
            int _1391 = in.m_474 + 3;
            int2 _6046 = int2(_84.get_width(), _84.get_height());
            int _6047 = _6046.x;
            uint4 _6061 = uint4((_84.read(uint2(int2(spvSMod(_1391, _6047), _1391 / _6047)), 0) * 255.0) + float4(0.5));
            out.m_1281 = float4(_21665.xyz, (_21665.w * as_type<float>(((_6061.x | (_6061.y << 8u)) | (_6061.z << 16u)) | (_6061.w << 24u))) * _1372);
            break;
        }
        if (_1194 || (_1192 == 1))
        {
            int _1411 = in.m_474 + 4;
            int2 _6124 = int2(_84.get_width(), _84.get_height());
            int _6125 = _6124.x;
            uint4 _6139 = uint4((_84.read(uint2(int2(spvSMod(_1411, _6125), _1411 / _6125)), 0) * 255.0) + float4(0.5));
            int _6090 = in.m_474 + 5;
            int2 _6171 = int2(_84.get_width(), _84.get_height());
            int _6172 = _6171.x;
            uint4 _6186 = uint4((_84.read(uint2(int2(spvSMod(_6090, _6172), _6090 / _6172)), 0) * 255.0) + float4(0.5));
            int _6073 = in.m_474 + 6;
            int2 _6228 = int2(_84.get_width(), _84.get_height());
            int _6229 = _6228.x;
            uint4 _6243 = uint4((_84.read(uint2(int2(spvSMod(_6073, _6229), _6073 / _6229)), 0) * 255.0) + float4(0.5));
            int _6194 = in.m_474 + 7;
            int2 _6275 = int2(_84.get_width(), _84.get_height());
            int _6276 = _6275.x;
            uint4 _6290 = uint4((_84.read(uint2(int2(spvSMod(_6194, _6276), _6194 / _6276)), 0) * 255.0) + float4(0.5));
            int _6080 = in.m_474 + 8;
            int2 _6332 = int2(_84.get_width(), _84.get_height());
            int _6333 = _6332.x;
            uint4 _6347 = uint4((_84.read(uint2(int2(spvSMod(_6080, _6333), _6080 / _6333)), 0) * 255.0) + float4(0.5));
            int _6298 = in.m_474 + 9;
            int2 _6379 = int2(_84.get_width(), _84.get_height());
            int _6380 = _6379.x;
            uint4 _6394 = uint4((_84.read(uint2(int2(spvSMod(_6298, _6380), _6298 / _6380)), 0) * 255.0) + float4(0.5));
            float2 _6082 = ((float2(as_type<float>(((_6139.x | (_6139.y << 8u)) | (_6139.z << 16u)) | (_6139.w << 24u)), as_type<float>(((_6186.x | (_6186.y << 8u)) | (_6186.z << 16u)) | (_6186.w << 24u))) * in.m_303.x) + (float2(as_type<float>(((_6243.x | (_6243.y << 8u)) | (_6243.z << 16u)) | (_6243.w << 24u)), as_type<float>(((_6290.x | (_6290.y << 8u)) | (_6290.z << 16u)) | (_6290.w << 24u))) * in.m_303.y)) + float2(as_type<float>(((_6347.x | (_6347.y << 8u)) | (_6347.z << 16u)) | (_6347.w << 24u)), as_type<float>(((_6394.x | (_6394.y << 8u)) | (_6394.z << 16u)) | (_6394.w << 24u)));
            int2 _6450 = int2(_84.get_width(), _84.get_height());
            int _6451 = _6450.x;
            uint4 _6465 = uint4((_84.read(uint2(int2(spvSMod(_1287, _6451), _1287 / _6451)), 0) * 255.0) + float4(0.5));
            int _6416 = in.m_474 + 11;
            int2 _6497 = int2(_84.get_width(), _84.get_height());
            int _6498 = _6497.x;
            uint4 _6512 = uint4((_84.read(uint2(int2(spvSMod(_6416, _6498), _6416 / _6498)), 0) * 255.0) + float4(0.5));
            int _6402 = in.m_474 + 12;
            int2 _6554 = int2(_84.get_width(), _84.get_height());
            int _6555 = _6554.x;
            uint4 _6569 = uint4((_84.read(uint2(int2(spvSMod(_6402, _6555), _6402 / _6555)), 0) * 255.0) + float4(0.5));
            int _6520 = in.m_474 + 13;
            int2 _6601 = int2(_84.get_width(), _84.get_height());
            int _6602 = _6601.x;
            uint4 _6616 = uint4((_84.read(uint2(int2(spvSMod(_6520, _6602), _6520 / _6602)), 0) * 255.0) + float4(0.5));
            float4 _6408 = float4(as_type<float>(((_6465.x | (_6465.y << 8u)) | (_6465.z << 16u)) | (_6465.w << 24u)), as_type<float>(((_6512.x | (_6512.y << 8u)) | (_6512.z << 16u)) | (_6512.w << 24u)), as_type<float>(((_6569.x | (_6569.y << 8u)) | (_6569.z << 16u)) | (_6569.w << 24u)), as_type<float>(((_6616.x | (_6616.y << 8u)) | (_6616.z << 16u)) | (_6616.w << 24u)));
            float _21477;
            if (_1194)
            {
                float2 _1427 = fast::max(fwidth(_6082), float2(9.9999997473787516355514526367188e-05));
                float2 _1437 = fast::min(_6082 - _6408.xy, _6408.zw - _6082);
                _21477 = fast::clamp((_1437.x / _1427.x) + 0.5, 0.0, 1.0) * fast::clamp((_1437.y / _1427.y) + 0.5, 0.0, 1.0);
            }
            else
            {
                int _1457 = in.m_474 + 14;
                int2 _6672 = int2(_84.get_width(), _84.get_height());
                int _6673 = _6672.x;
                uint4 _6687 = uint4((_84.read(uint2(int2(spvSMod(_1457, _6673), _1457 / _6673)), 0) * 255.0) + float4(0.5));
                int _6638 = in.m_474 + 15;
                int2 _6719 = int2(_84.get_width(), _84.get_height());
                int _6720 = _6719.x;
                uint4 _6734 = uint4((_84.read(uint2(int2(spvSMod(_6638, _6720), _6638 / _6720)), 0) * 255.0) + float4(0.5));
                int _6624 = in.m_474 + 16;
                int2 _6776 = int2(_84.get_width(), _84.get_height());
                int _6777 = _6776.x;
                uint4 _6791 = uint4((_84.read(uint2(int2(spvSMod(_6624, _6777), _6624 / _6777)), 0) * 255.0) + float4(0.5));
                int _6742 = in.m_474 + 17;
                int2 _6823 = int2(_84.get_width(), _84.get_height());
                int _6824 = _6823.x;
                uint4 _6838 = uint4((_84.read(uint2(int2(spvSMod(_6742, _6824), _6742 / _6824)), 0) * 255.0) + float4(0.5));
                float2 _6853 = (_6408.zw - _6408.xy) * 0.5;
                float2 _6859 = _6082 - (_6408.xy + _6853);
                float _21476;
                if (_6859.y < 0.0)
                {
                    _21476 = (_6859.x < 0.0) ? as_type<float>(((_6687.x | (_6687.y << 8u)) | (_6687.z << 16u)) | (_6687.w << 24u)) : as_type<float>(((_6734.x | (_6734.y << 8u)) | (_6734.z << 16u)) | (_6734.w << 24u));
                }
                else
                {
                    _21476 = (_6859.x < 0.0) ? as_type<float>(((_6838.x | (_6838.y << 8u)) | (_6838.z << 16u)) | (_6838.w << 24u)) : as_type<float>(((_6791.x | (_6791.y << 8u)) | (_6791.z << 16u)) | (_6791.w << 24u));
                }
                float2 _6895 = (abs(_6859) - _6853) + float2(_21476);
                float _6908 = (length(fast::max(_6895, float2(0.0))) + fast::min(fast::max(_6895.x, _6895.y), 0.0)) - _21476;
                _21477 = fast::clamp(0.5 - (_6908 / fast::max(fwidth(_6908), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
            }
            if (_21477 <= 0.0)
            {
                discard_fragment();
            }
            float _21550;
            do
            {
                int _6920 = in.m_474 + 1;
                int2 _6981 = int2(_84.get_width(), _84.get_height());
                int _6982 = _6981.x;
                uint4 _6996 = uint4((_84.read(uint2(int2(spvSMod(_6920, _6982), _6920 / _6982)), 0) * 255.0) + float4(0.5));
                if (int(((_6996.x | (_6996.y << 8u)) | (_6996.z << 16u)) | (_6996.w << 24u)) == 0)
                {
                    _21550 = 1.0;
                    break;
                }
                float _21479;
                _21479 = 0.0;
                bool _21506;
                float _21717;
                bool _21509;
                for (int _21478 = 0; _21478 < 4; _21509 = _21506, _21479 = _21717, _21478++)
                {
                    float2 _6943 = in.m_303 + ((float2(float(_21478 & 1), float(_21478 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _7172 = int2(_84.get_width(), _84.get_height());
                        int _7173 = _7172.x;
                        uint4 _7187 = uint4((_84.read(uint2(int2(spvSMod(_6920, _7173), _6920 / _7173)), 0) * 255.0) + float4(0.5));
                        int _7025 = int(((_7187.x | (_7187.y << 8u)) | (_7187.z << 16u)) | (_7187.w << 24u));
                        bool _21496;
                        bool _21507;
                        int _21480 = _7025;
                        for (;;)
                        {
                            if (_21480 != 0)
                            {
                                int _7032 = _21480 + 2;
                                int2 _7250 = int2(_84.get_width(), _84.get_height());
                                int _7251 = _7250.x;
                                uint4 _7265 = uint4((_84.read(uint2(int2(spvSMod(_7032, _7251), _7032 / _7251)), 0) * 255.0) + float4(0.5));
                                int _7216 = _21480 + 3;
                                int2 _7297 = int2(_84.get_width(), _84.get_height());
                                int _7298 = _7297.x;
                                uint4 _7312 = uint4((_84.read(uint2(int2(spvSMod(_7216, _7298), _7216 / _7298)), 0) * 255.0) + float4(0.5));
                                int _7199 = _21480 + 4;
                                int2 _7354 = int2(_84.get_width(), _84.get_height());
                                int _7355 = _7354.x;
                                uint4 _7369 = uint4((_84.read(uint2(int2(spvSMod(_7199, _7355), _7199 / _7355)), 0) * 255.0) + float4(0.5));
                                int _7320 = _21480 + 5;
                                int2 _7401 = int2(_84.get_width(), _84.get_height());
                                int _7402 = _7401.x;
                                uint4 _7416 = uint4((_84.read(uint2(int2(spvSMod(_7320, _7402), _7320 / _7402)), 0) * 255.0) + float4(0.5));
                                int _7206 = _21480 + 6;
                                int2 _7458 = int2(_84.get_width(), _84.get_height());
                                int _7459 = _7458.x;
                                uint4 _7473 = uint4((_84.read(uint2(int2(spvSMod(_7206, _7459), _7206 / _7459)), 0) * 255.0) + float4(0.5));
                                int _7424 = _21480 + 7;
                                int2 _7505 = int2(_84.get_width(), _84.get_height());
                                int _7506 = _7505.x;
                                uint4 _7520 = uint4((_84.read(uint2(int2(spvSMod(_7424, _7506), _7424 / _7506)), 0) * 255.0) + float4(0.5));
                                float2 _7208 = ((float2(as_type<float>(((_7265.x | (_7265.y << 8u)) | (_7265.z << 16u)) | (_7265.w << 24u)), as_type<float>(((_7312.x | (_7312.y << 8u)) | (_7312.z << 16u)) | (_7312.w << 24u))) * _6943.x) + (float2(as_type<float>(((_7369.x | (_7369.y << 8u)) | (_7369.z << 16u)) | (_7369.w << 24u)), as_type<float>(((_7416.x | (_7416.y << 8u)) | (_7416.z << 16u)) | (_7416.w << 24u))) * _6943.y)) + float2(as_type<float>(((_7473.x | (_7473.y << 8u)) | (_7473.z << 16u)) | (_7473.w << 24u)), as_type<float>(((_7520.x | (_7520.y << 8u)) | (_7520.z << 16u)) | (_7520.w << 24u)));
                                int _7036 = _21480 + 1;
                                int2 _7546 = int2(_84.get_width(), _84.get_height());
                                int _7547 = _7546.x;
                                uint4 _7561 = uint4((_84.read(uint2(int2(spvSMod(_7036, _7547), _7036 / _7547)), 0) * 255.0) + float4(0.5));
                                if (int(((_7561.x | (_7561.y << 8u)) | (_7561.z << 16u)) | (_7561.w << 24u)) == 1)
                                {
                                    int _7042 = _21480 + 9;
                                    int2 _7587 = int2(_84.get_width(), _84.get_height());
                                    int _7588 = _7587.x;
                                    uint4 _7602 = uint4((_84.read(uint2(int2(spvSMod(_7042, _7588), _7042 / _7588)), 0) * 255.0) + float4(0.5));
                                    int _7044 = int(((_7602.x | (_7602.y << 8u)) | (_7602.z << 16u)) | (_7602.w << 24u));
                                    int _7046 = _21480 + 10;
                                    int _21487;
                                    _21487 = 0;
                                    int _21720;
                                    for (int _21485 = _7046; _21485 < (_7046 + (_7044 * 4)); _21487 = _21720, _21485 += 4)
                                    {
                                        int2 _7658 = int2(_84.get_width(), _84.get_height());
                                        int _7659 = _7658.x;
                                        uint4 _7673 = uint4((_84.read(uint2(int2(spvSMod(_21485, _7659), _21485 / _7659)), 0) * 255.0) + float4(0.5));
                                        float _7632 = as_type<float>(((_7673.x | (_7673.y << 8u)) | (_7673.z << 16u)) | (_7673.w << 24u));
                                        int _7624 = _21485 + 1;
                                        int2 _7705 = int2(_84.get_width(), _84.get_height());
                                        int _7706 = _7705.x;
                                        uint4 _7720 = uint4((_84.read(uint2(int2(spvSMod(_7624, _7706), _7624 / _7706)), 0) * 255.0) + float4(0.5));
                                        float _7679 = as_type<float>(((_7720.x | (_7720.y << 8u)) | (_7720.z << 16u)) | (_7720.w << 24u));
                                        int _7610 = _21485 + 2;
                                        int2 _7762 = int2(_84.get_width(), _84.get_height());
                                        int _7763 = _7762.x;
                                        uint4 _7777 = uint4((_84.read(uint2(int2(spvSMod(_7610, _7763), _7610 / _7763)), 0) * 255.0) + float4(0.5));
                                        int _7728 = _21485 + 3;
                                        int2 _7809 = int2(_84.get_width(), _84.get_height());
                                        int _7810 = _7809.x;
                                        uint4 _7824 = uint4((_84.read(uint2(int2(spvSMod(_7728, _7810), _7728 / _7810)), 0) * 255.0) + float4(0.5));
                                        float _7783 = as_type<float>(((_7824.x | (_7824.y << 8u)) | (_7824.z << 16u)) | (_7824.w << 24u));
                                        bool _7069 = (_7679 <= _7208.y) != (_7783 <= _7208.y);
                                        bool _7095;
                                        if (_7069)
                                        {
                                            _7095 = (_7632 + (((_7208.y - _7679) * (as_type<float>(((_7777.x | (_7777.y << 8u)) | (_7777.z << 16u)) | (_7777.w << 24u)) - _7632)) / (_7783 - _7679))) > _7208.x;
                                        }
                                        else
                                        {
                                            _7095 = _7069;
                                        }
                                        if (_7095)
                                        {
                                            _21720 = _21487 + ((_7783 > _7679) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _21720 = _21487;
                                        }
                                    }
                                    int _7111 = _21480 + 8;
                                    int2 _7850 = int2(_84.get_width(), _84.get_height());
                                    int _7851 = _7850.x;
                                    uint4 _7865 = uint4((_84.read(uint2(int2(spvSMod(_7111, _7851), _7111 / _7851)), 0) * 255.0) + float4(0.5));
                                    bool _21488;
                                    if ((((_7865.x | (_7865.y << 8u)) | (_7865.z << 16u)) | (_7865.w << 24u)) == 0u)
                                    {
                                        _21488 = _21487 == 0;
                                    }
                                    else
                                    {
                                        _21488 = (_21487 & 1) == 0;
                                    }
                                    if (_21488)
                                    {
                                        _21507 = false;
                                        _21496 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _7127 = _21480 + 8;
                                    int2 _7921 = int2(_84.get_width(), _84.get_height());
                                    int _7922 = _7921.x;
                                    uint4 _7936 = uint4((_84.read(uint2(int2(spvSMod(_7127, _7922), _7127 / _7922)), 0) * 255.0) + float4(0.5));
                                    int _7887 = _21480 + 9;
                                    int2 _7968 = int2(_84.get_width(), _84.get_height());
                                    int _7969 = _7968.x;
                                    uint4 _7983 = uint4((_84.read(uint2(int2(spvSMod(_7887, _7969), _7887 / _7969)), 0) * 255.0) + float4(0.5));
                                    int _7873 = _21480 + 10;
                                    int2 _8025 = int2(_84.get_width(), _84.get_height());
                                    int _8026 = _8025.x;
                                    uint4 _8040 = uint4((_84.read(uint2(int2(spvSMod(_7873, _8026), _7873 / _8026)), 0) * 255.0) + float4(0.5));
                                    int _7991 = _21480 + 11;
                                    int2 _8072 = int2(_84.get_width(), _84.get_height());
                                    int _8073 = _8072.x;
                                    uint4 _8087 = uint4((_84.read(uint2(int2(spvSMod(_7991, _8073), _7991 / _8073)), 0) * 255.0) + float4(0.5));
                                    float4 _7879 = float4(as_type<float>(((_7936.x | (_7936.y << 8u)) | (_7936.z << 16u)) | (_7936.w << 24u)), as_type<float>(((_7983.x | (_7983.y << 8u)) | (_7983.z << 16u)) | (_7983.w << 24u)), as_type<float>(((_8040.x | (_8040.y << 8u)) | (_8040.z << 16u)) | (_8040.w << 24u)), as_type<float>(((_8087.x | (_8087.y << 8u)) | (_8087.z << 16u)) | (_8087.w << 24u)));
                                    int _7130 = _21480 + 12;
                                    int2 _8143 = int2(_84.get_width(), _84.get_height());
                                    int _8144 = _8143.x;
                                    uint4 _8158 = uint4((_84.read(uint2(int2(spvSMod(_7130, _8144), _7130 / _8144)), 0) * 255.0) + float4(0.5));
                                    int _8109 = _21480 + 13;
                                    int2 _8190 = int2(_84.get_width(), _84.get_height());
                                    int _8191 = _8190.x;
                                    uint4 _8205 = uint4((_84.read(uint2(int2(spvSMod(_8109, _8191), _8109 / _8191)), 0) * 255.0) + float4(0.5));
                                    int _8095 = _21480 + 14;
                                    int2 _8247 = int2(_84.get_width(), _84.get_height());
                                    int _8248 = _8247.x;
                                    uint4 _8262 = uint4((_84.read(uint2(int2(spvSMod(_8095, _8248), _8095 / _8248)), 0) * 255.0) + float4(0.5));
                                    int _8213 = _21480 + 15;
                                    int2 _8294 = int2(_84.get_width(), _84.get_height());
                                    int _8295 = _8294.x;
                                    uint4 _8309 = uint4((_84.read(uint2(int2(spvSMod(_8213, _8295), _8213 / _8295)), 0) * 255.0) + float4(0.5));
                                    bool _21484;
                                    do
                                    {
                                        bool _8326 = any(_7208 < _7879.xy);
                                        bool _8335;
                                        if (!_8326)
                                        {
                                            _8335 = any(_7208 >= _7879.zw);
                                        }
                                        else
                                        {
                                            _8335 = _8326;
                                        }
                                        if (_8335)
                                        {
                                            _21484 = false;
                                            break;
                                        }
                                        float2 _8343 = (_7879.zw - _7879.xy) * 0.5;
                                        float2 _8349 = _7208 - (_7879.xy + _8343);
                                        float _21483;
                                        if (_8349.y < 0.0)
                                        {
                                            _21483 = (_8349.x < 0.0) ? as_type<float>(((_8158.x | (_8158.y << 8u)) | (_8158.z << 16u)) | (_8158.w << 24u)) : as_type<float>(((_8205.x | (_8205.y << 8u)) | (_8205.z << 16u)) | (_8205.w << 24u));
                                        }
                                        else
                                        {
                                            _21483 = (_8349.x < 0.0) ? as_type<float>(((_8309.x | (_8309.y << 8u)) | (_8309.z << 16u)) | (_8309.w << 24u)) : as_type<float>(((_8262.x | (_8262.y << 8u)) | (_8262.z << 16u)) | (_8262.w << 24u));
                                        }
                                        float2 _8387 = fast::max((abs(_8349) - _8343) + float2(_21483), float2(0.0));
                                        _21484 = dot(_8387, _8387) <= (_21483 * _21483);
                                        break;
                                    } while(false);
                                    if (!_21484)
                                    {
                                        _21507 = false;
                                        _21496 = true;
                                        break;
                                    }
                                }
                                int2 _8422 = int2(_84.get_width(), _84.get_height());
                                int _8423 = _8422.x;
                                uint4 _8437 = uint4((_84.read(uint2(int2(spvSMod(_21480, _8423), _21480 / _8423)), 0) * 255.0) + float4(0.5));
                                _21480 = int(((_8437.x | (_8437.y << 8u)) | (_8437.z << 16u)) | (_8437.w << 24u));
                                continue;
                            }
                            else
                            {
                                _21507 = _21509;
                                _21496 = false;
                                break;
                            }
                        }
                        if (_21496)
                        {
                            _21506 = _21507;
                            break;
                        }
                        _21506 = true;
                        break;
                    } while(false);
                    if (_21506)
                    {
                        _21717 = _21479 + 0.25;
                    }
                    else
                    {
                        _21717 = _21479;
                    }
                }
                _21550 = _21479;
                break;
            } while(false);
            float _1482 = fast::min(_21477, _21550);
            if (_1482 <= 0.0)
            {
                discard_fragment();
            }
            int _1490 = in.m_474 + 2;
            int2 _8463 = int2(_84.get_width(), _84.get_height());
            int _8464 = _8463.x;
            uint4 _8478 = uint4((_84.read(uint2(int2(spvSMod(_1490, _8464), _1490 / _8464)), 0) * 255.0) + float4(0.5));
            int _1493 = int(((_8478.x | (_8478.y << 8u)) | (_8478.z << 16u)) | (_8478.w << 24u));
            float4 _21562;
            do
            {
                int2 _8680 = int2(_84.get_width(), _84.get_height());
                int _8681 = _8680.x;
                uint4 _8695 = uint4((_84.read(uint2(int2(spvSMod(_1493, _8681), _1493 / _8681)), 0) * 255.0) + float4(0.5));
                int _8510 = int(((_8695.x | (_8695.y << 8u)) | (_8695.z << 16u)) | (_8695.w << 24u));
                if (_8510 == 0)
                {
                    int _8515 = _1493 + 1;
                    int2 _8709 = int2(_84.get_width(), _84.get_height());
                    int _8710 = _8709.x;
                    _21562 = float4(uint4((_84.read(uint2(int2(spvSMod(_8515, _8710), _8515 / _8710)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _8520 = _1493 + 1;
                int2 _8766 = int2(_84.get_width(), _84.get_height());
                int _8767 = _8766.x;
                uint4 _8781 = uint4((_84.read(uint2(int2(spvSMod(_8520, _8767), _8520 / _8767)), 0) * 255.0) + float4(0.5));
                int _8732 = _1493 + 2;
                int2 _8813 = int2(_84.get_width(), _84.get_height());
                int _8814 = _8813.x;
                uint4 _8828 = uint4((_84.read(uint2(int2(spvSMod(_8732, _8814), _8732 / _8814)), 0) * 255.0) + float4(0.5));
                float2 _8522 = in.m_303 - float2(as_type<float>(((_8781.x | (_8781.y << 8u)) | (_8781.z << 16u)) | (_8781.w << 24u)), as_type<float>(((_8828.x | (_8828.y << 8u)) | (_8828.z << 16u)) | (_8828.w << 24u)));
                int _8524 = _1493 + 3;
                int2 _8870 = int2(_84.get_width(), _84.get_height());
                int _8871 = _8870.x;
                uint4 _8885 = uint4((_84.read(uint2(int2(spvSMod(_8524, _8871), _8524 / _8871)), 0) * 255.0) + float4(0.5));
                float _8844 = as_type<float>(((_8885.x | (_8885.y << 8u)) | (_8885.z << 16u)) | (_8885.w << 24u));
                int _8836 = _1493 + 4;
                int2 _8917 = int2(_84.get_width(), _84.get_height());
                int _8918 = _8917.x;
                uint4 _8932 = uint4((_84.read(uint2(int2(spvSMod(_8836, _8918), _8836 / _8918)), 0) * 255.0) + float4(0.5));
                float _21551;
                if (_8510 == 1)
                {
                    _21551 = dot(_8522, float2(_8844, as_type<float>(((_8932.x | (_8932.y << 8u)) | (_8932.z << 16u)) | (_8932.w << 24u))));
                }
                else
                {
                    float _21552;
                    if (_8510 == 2)
                    {
                        _21552 = length(_8522) * _8844;
                    }
                    else
                    {
                        _21552 = fract(((precise::atan2(_8522.y, _8522.x) * 0.15915493667125701904296875) + 0.5) - _8844);
                    }
                    _21551 = _21552;
                }
                int _8556 = _1493 + 5;
                int2 _8958 = int2(_84.get_width(), _84.get_height());
                int _8959 = _8958.x;
                uint4 _8973 = uint4((_84.read(uint2(int2(spvSMod(_8556, _8959), _8556 / _8959)), 0) * 255.0) + float4(0.5));
                int _8558 = int(((_8973.x | (_8973.y << 8u)) | (_8973.z << 16u)) | (_8973.w << 24u));
                float _21553;
                if (_8558 == 1)
                {
                    _21553 = fract(_21551);
                }
                else
                {
                    _21553 = _21551;
                }
                float _21554;
                if (_8558 == 2)
                {
                    _21554 = 1.0 - abs(mod(_21553, 2.0) - 1.0);
                }
                else
                {
                    _21554 = _21553;
                }
                int _8575 = _1493 + 6;
                int2 _8999 = int2(_84.get_width(), _84.get_height());
                int _9000 = _8999.x;
                uint4 _9014 = uint4((_84.read(uint2(int2(spvSMod(_8575, _9000), _8575 / _9000)), 0) * 255.0) + float4(0.5));
                int _8577 = int(((_9014.x | (_9014.y << 8u)) | (_9014.z << 16u)) | (_9014.w << 24u));
                int _8579 = _1493 + 7;
                if (_8577 == 0)
                {
                    _21562 = float4(0.0);
                    break;
                }
                if ((_8577 == 1) || (_21554 <= 0.0))
                {
                    int _8591 = _1493 + 8;
                    int2 _9028 = int2(_84.get_width(), _84.get_height());
                    int _9029 = _9028.x;
                    _21562 = float4(uint4((_84.read(uint2(int2(spvSMod(_8591, _9029), _8591 / _9029)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_21554 >= 1.0)
                {
                    int _8601 = (_8579 + (2 * _8577)) - 1;
                    int2 _9057 = int2(_84.get_width(), _84.get_height());
                    int _9058 = _9057.x;
                    _21562 = float4(uint4((_84.read(uint2(int2(spvSMod(_8601, _9058), _8601 / _9058)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _21557;
                _21557 = _8579;
                int _21555 = 1;
                for (;;)
                {
                    bool _8609 = _21555 < (_8577 - 1);
                    bool _8617;
                    if (_8609)
                    {
                        int _8613 = _21557 + 2;
                        int2 _9104 = int2(_84.get_width(), _84.get_height());
                        int _9105 = _9104.x;
                        uint4 _9119 = uint4((_84.read(uint2(int2(spvSMod(_8613, _9105), _8613 / _9105)), 0) * 255.0) + float4(0.5));
                        _8617 = _21554 > as_type<float>(((_9119.x | (_9119.y << 8u)) | (_9119.z << 16u)) | (_9119.w << 24u));
                    }
                    else
                    {
                        _8617 = _8609;
                    }
                    if (_8617)
                    {
                        _21557 += 2;
                        _21555++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _9151 = int2(_84.get_width(), _84.get_height());
                int _9152 = _9151.x;
                uint4 _9166 = uint4((_84.read(uint2(int2(spvSMod(_21557, _9152), _21557 / _9152)), 0) * 255.0) + float4(0.5));
                float _9125 = as_type<float>(((_9166.x | (_9166.y << 8u)) | (_9166.z << 16u)) | (_9166.w << 24u));
                int _8628 = _21557 + 2;
                int2 _9198 = int2(_84.get_width(), _84.get_height());
                int _9199 = _9198.x;
                uint4 _9213 = uint4((_84.read(uint2(int2(spvSMod(_8628, _9199), _8628 / _9199)), 0) * 255.0) + float4(0.5));
                float _9172 = as_type<float>(((_9213.x | (_9213.y << 8u)) | (_9213.z << 16u)) | (_9213.w << 24u));
                int _8631 = _21557 + 1;
                int2 _9227 = int2(_84.get_width(), _84.get_height());
                int _9228 = _9227.x;
                int _8634 = _21557 + 3;
                int2 _9256 = int2(_84.get_width(), _84.get_height());
                int _9257 = _9256.x;
                float _21560;
                if (_9172 > _9125)
                {
                    _21560 = fast::clamp((_21554 - _9125) / (_9172 - _9125), 0.0, 1.0);
                }
                else
                {
                    _21560 = 0.0;
                }
                _21562 = mix(float4(uint4((_84.read(uint2(int2(spvSMod(_8631, _9228), _8631 / _9228)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_84.read(uint2(int2(spvSMod(_8634, _9257), _8634 / _9257)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21560));
                break;
            } while(false);
            int _1501 = in.m_474 + 3;
            int2 _9303 = int2(_84.get_width(), _84.get_height());
            int _9304 = _9303.x;
            uint4 _9318 = uint4((_84.read(uint2(int2(spvSMod(_1501, _9304), _1501 / _9304)), 0) * 255.0) + float4(0.5));
            out.m_1281 = float4(_21562.xyz, (_21562.w * as_type<float>(((_9318.x | (_9318.y << 8u)) | (_9318.z << 16u)) | (_9318.w << 24u))) * _1482);
            break;
        }
        bool _1513 = _1192 == 4;
        bool _1515 = _1192 == 5;
        bool _1518 = _1192 == 6;
        bool _1519 = (_1513 || _1515) || _1518;
        if (_1519)
        {
            int _1524 = in.m_474 + 4;
            int2 _9381 = int2(_84.get_width(), _84.get_height());
            int _9382 = _9381.x;
            uint4 _9396 = uint4((_84.read(uint2(int2(spvSMod(_1524, _9382), _1524 / _9382)), 0) * 255.0) + float4(0.5));
            int _9347 = in.m_474 + 5;
            int2 _9428 = int2(_84.get_width(), _84.get_height());
            int _9429 = _9428.x;
            uint4 _9443 = uint4((_84.read(uint2(int2(spvSMod(_9347, _9429), _9347 / _9429)), 0) * 255.0) + float4(0.5));
            int _9330 = in.m_474 + 6;
            int2 _9485 = int2(_84.get_width(), _84.get_height());
            int _9486 = _9485.x;
            uint4 _9500 = uint4((_84.read(uint2(int2(spvSMod(_9330, _9486), _9330 / _9486)), 0) * 255.0) + float4(0.5));
            int _9451 = in.m_474 + 7;
            int2 _9532 = int2(_84.get_width(), _84.get_height());
            int _9533 = _9532.x;
            uint4 _9547 = uint4((_84.read(uint2(int2(spvSMod(_9451, _9533), _9451 / _9533)), 0) * 255.0) + float4(0.5));
            int _9337 = in.m_474 + 8;
            int2 _9589 = int2(_84.get_width(), _84.get_height());
            int _9590 = _9589.x;
            uint4 _9604 = uint4((_84.read(uint2(int2(spvSMod(_9337, _9590), _9337 / _9590)), 0) * 255.0) + float4(0.5));
            int _9555 = in.m_474 + 9;
            int2 _9636 = int2(_84.get_width(), _84.get_height());
            int _9637 = _9636.x;
            uint4 _9651 = uint4((_84.read(uint2(int2(spvSMod(_9555, _9637), _9555 / _9637)), 0) * 255.0) + float4(0.5));
            float2 _9339 = ((float2(as_type<float>(((_9396.x | (_9396.y << 8u)) | (_9396.z << 16u)) | (_9396.w << 24u)), as_type<float>(((_9443.x | (_9443.y << 8u)) | (_9443.z << 16u)) | (_9443.w << 24u))) * in.m_303.x) + (float2(as_type<float>(((_9500.x | (_9500.y << 8u)) | (_9500.z << 16u)) | (_9500.w << 24u)), as_type<float>(((_9547.x | (_9547.y << 8u)) | (_9547.z << 16u)) | (_9547.w << 24u))) * in.m_303.y)) + float2(as_type<float>(((_9604.x | (_9604.y << 8u)) | (_9604.z << 16u)) | (_9604.w << 24u)), as_type<float>(((_9651.x | (_9651.y << 8u)) | (_9651.z << 16u)) | (_9651.w << 24u)));
            int2 _9707 = int2(_84.get_width(), _84.get_height());
            int _9708 = _9707.x;
            uint4 _9722 = uint4((_84.read(uint2(int2(spvSMod(_1287, _9708), _1287 / _9708)), 0) * 255.0) + float4(0.5));
            int _9673 = in.m_474 + 11;
            int2 _9754 = int2(_84.get_width(), _84.get_height());
            int _9755 = _9754.x;
            uint4 _9769 = uint4((_84.read(uint2(int2(spvSMod(_9673, _9755), _9673 / _9755)), 0) * 255.0) + float4(0.5));
            int _9659 = in.m_474 + 12;
            int2 _9811 = int2(_84.get_width(), _84.get_height());
            int _9812 = _9811.x;
            uint4 _9826 = uint4((_84.read(uint2(int2(spvSMod(_9659, _9812), _9659 / _9812)), 0) * 255.0) + float4(0.5));
            int _9777 = in.m_474 + 13;
            int2 _9858 = int2(_84.get_width(), _84.get_height());
            int _9859 = _9858.x;
            uint4 _9873 = uint4((_84.read(uint2(int2(spvSMod(_9777, _9859), _9777 / _9859)), 0) * 255.0) + float4(0.5));
            float4 _9665 = float4(as_type<float>(((_9722.x | (_9722.y << 8u)) | (_9722.z << 16u)) | (_9722.w << 24u)), as_type<float>(((_9769.x | (_9769.y << 8u)) | (_9769.z << 16u)) | (_9769.w << 24u)), as_type<float>(((_9826.x | (_9826.y << 8u)) | (_9826.z << 16u)) | (_9826.w << 24u)), as_type<float>(((_9873.x | (_9873.y << 8u)) | (_9873.z << 16u)) | (_9873.w << 24u)));
            float2 _1535 = fwidth(_9339);
            float2 _1536 = fast::max(_1535, float2(9.9999997473787516355514526367188e-05));
            float2 _1541 = _9339 - _9665.xy;
            float2 _1546 = fast::min(_1541, _9665.zw - _9339);
            float _1562 = fast::clamp((_1546.x / _1536.x) + 0.5, 0.0, 1.0) * fast::clamp((_1546.y / _1536.y) + 0.5, 0.0, 1.0);
            if (_1562 <= 0.0)
            {
                discard_fragment();
            }
            float _21440;
            do
            {
                int _9885 = in.m_474 + 1;
                int2 _9946 = int2(_84.get_width(), _84.get_height());
                int _9947 = _9946.x;
                uint4 _9961 = uint4((_84.read(uint2(int2(spvSMod(_9885, _9947), _9885 / _9947)), 0) * 255.0) + float4(0.5));
                if (int(((_9961.x | (_9961.y << 8u)) | (_9961.z << 16u)) | (_9961.w << 24u)) == 0)
                {
                    _21440 = 1.0;
                    break;
                }
                float _21373;
                _21373 = 0.0;
                bool _21400;
                float _21704;
                bool _21403;
                for (int _21372 = 0; _21372 < 4; _21403 = _21400, _21373 = _21704, _21372++)
                {
                    float2 _9908 = in.m_303 + ((float2(float(_21372 & 1), float(_21372 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _10137 = int2(_84.get_width(), _84.get_height());
                        int _10138 = _10137.x;
                        uint4 _10152 = uint4((_84.read(uint2(int2(spvSMod(_9885, _10138), _9885 / _10138)), 0) * 255.0) + float4(0.5));
                        int _9990 = int(((_10152.x | (_10152.y << 8u)) | (_10152.z << 16u)) | (_10152.w << 24u));
                        bool _21390;
                        bool _21401;
                        int _21374 = _9990;
                        for (;;)
                        {
                            if (_21374 != 0)
                            {
                                int _9997 = _21374 + 2;
                                int2 _10215 = int2(_84.get_width(), _84.get_height());
                                int _10216 = _10215.x;
                                uint4 _10230 = uint4((_84.read(uint2(int2(spvSMod(_9997, _10216), _9997 / _10216)), 0) * 255.0) + float4(0.5));
                                int _10181 = _21374 + 3;
                                int2 _10262 = int2(_84.get_width(), _84.get_height());
                                int _10263 = _10262.x;
                                uint4 _10277 = uint4((_84.read(uint2(int2(spvSMod(_10181, _10263), _10181 / _10263)), 0) * 255.0) + float4(0.5));
                                int _10164 = _21374 + 4;
                                int2 _10319 = int2(_84.get_width(), _84.get_height());
                                int _10320 = _10319.x;
                                uint4 _10334 = uint4((_84.read(uint2(int2(spvSMod(_10164, _10320), _10164 / _10320)), 0) * 255.0) + float4(0.5));
                                int _10285 = _21374 + 5;
                                int2 _10366 = int2(_84.get_width(), _84.get_height());
                                int _10367 = _10366.x;
                                uint4 _10381 = uint4((_84.read(uint2(int2(spvSMod(_10285, _10367), _10285 / _10367)), 0) * 255.0) + float4(0.5));
                                int _10171 = _21374 + 6;
                                int2 _10423 = int2(_84.get_width(), _84.get_height());
                                int _10424 = _10423.x;
                                uint4 _10438 = uint4((_84.read(uint2(int2(spvSMod(_10171, _10424), _10171 / _10424)), 0) * 255.0) + float4(0.5));
                                int _10389 = _21374 + 7;
                                int2 _10470 = int2(_84.get_width(), _84.get_height());
                                int _10471 = _10470.x;
                                uint4 _10485 = uint4((_84.read(uint2(int2(spvSMod(_10389, _10471), _10389 / _10471)), 0) * 255.0) + float4(0.5));
                                float2 _10173 = ((float2(as_type<float>(((_10230.x | (_10230.y << 8u)) | (_10230.z << 16u)) | (_10230.w << 24u)), as_type<float>(((_10277.x | (_10277.y << 8u)) | (_10277.z << 16u)) | (_10277.w << 24u))) * _9908.x) + (float2(as_type<float>(((_10334.x | (_10334.y << 8u)) | (_10334.z << 16u)) | (_10334.w << 24u)), as_type<float>(((_10381.x | (_10381.y << 8u)) | (_10381.z << 16u)) | (_10381.w << 24u))) * _9908.y)) + float2(as_type<float>(((_10438.x | (_10438.y << 8u)) | (_10438.z << 16u)) | (_10438.w << 24u)), as_type<float>(((_10485.x | (_10485.y << 8u)) | (_10485.z << 16u)) | (_10485.w << 24u)));
                                int _10001 = _21374 + 1;
                                int2 _10511 = int2(_84.get_width(), _84.get_height());
                                int _10512 = _10511.x;
                                uint4 _10526 = uint4((_84.read(uint2(int2(spvSMod(_10001, _10512), _10001 / _10512)), 0) * 255.0) + float4(0.5));
                                if (int(((_10526.x | (_10526.y << 8u)) | (_10526.z << 16u)) | (_10526.w << 24u)) == 1)
                                {
                                    int _10007 = _21374 + 9;
                                    int2 _10552 = int2(_84.get_width(), _84.get_height());
                                    int _10553 = _10552.x;
                                    uint4 _10567 = uint4((_84.read(uint2(int2(spvSMod(_10007, _10553), _10007 / _10553)), 0) * 255.0) + float4(0.5));
                                    int _10009 = int(((_10567.x | (_10567.y << 8u)) | (_10567.z << 16u)) | (_10567.w << 24u));
                                    int _10011 = _21374 + 10;
                                    int _21381;
                                    _21381 = 0;
                                    int _21707;
                                    for (int _21379 = _10011; _21379 < (_10011 + (_10009 * 4)); _21381 = _21707, _21379 += 4)
                                    {
                                        int2 _10623 = int2(_84.get_width(), _84.get_height());
                                        int _10624 = _10623.x;
                                        uint4 _10638 = uint4((_84.read(uint2(int2(spvSMod(_21379, _10624), _21379 / _10624)), 0) * 255.0) + float4(0.5));
                                        float _10597 = as_type<float>(((_10638.x | (_10638.y << 8u)) | (_10638.z << 16u)) | (_10638.w << 24u));
                                        int _10589 = _21379 + 1;
                                        int2 _10670 = int2(_84.get_width(), _84.get_height());
                                        int _10671 = _10670.x;
                                        uint4 _10685 = uint4((_84.read(uint2(int2(spvSMod(_10589, _10671), _10589 / _10671)), 0) * 255.0) + float4(0.5));
                                        float _10644 = as_type<float>(((_10685.x | (_10685.y << 8u)) | (_10685.z << 16u)) | (_10685.w << 24u));
                                        int _10575 = _21379 + 2;
                                        int2 _10727 = int2(_84.get_width(), _84.get_height());
                                        int _10728 = _10727.x;
                                        uint4 _10742 = uint4((_84.read(uint2(int2(spvSMod(_10575, _10728), _10575 / _10728)), 0) * 255.0) + float4(0.5));
                                        int _10693 = _21379 + 3;
                                        int2 _10774 = int2(_84.get_width(), _84.get_height());
                                        int _10775 = _10774.x;
                                        uint4 _10789 = uint4((_84.read(uint2(int2(spvSMod(_10693, _10775), _10693 / _10775)), 0) * 255.0) + float4(0.5));
                                        float _10748 = as_type<float>(((_10789.x | (_10789.y << 8u)) | (_10789.z << 16u)) | (_10789.w << 24u));
                                        bool _10034 = (_10644 <= _10173.y) != (_10748 <= _10173.y);
                                        bool _10060;
                                        if (_10034)
                                        {
                                            _10060 = (_10597 + (((_10173.y - _10644) * (as_type<float>(((_10742.x | (_10742.y << 8u)) | (_10742.z << 16u)) | (_10742.w << 24u)) - _10597)) / (_10748 - _10644))) > _10173.x;
                                        }
                                        else
                                        {
                                            _10060 = _10034;
                                        }
                                        if (_10060)
                                        {
                                            _21707 = _21381 + ((_10748 > _10644) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _21707 = _21381;
                                        }
                                    }
                                    int _10076 = _21374 + 8;
                                    int2 _10815 = int2(_84.get_width(), _84.get_height());
                                    int _10816 = _10815.x;
                                    uint4 _10830 = uint4((_84.read(uint2(int2(spvSMod(_10076, _10816), _10076 / _10816)), 0) * 255.0) + float4(0.5));
                                    bool _21382;
                                    if ((((_10830.x | (_10830.y << 8u)) | (_10830.z << 16u)) | (_10830.w << 24u)) == 0u)
                                    {
                                        _21382 = _21381 == 0;
                                    }
                                    else
                                    {
                                        _21382 = (_21381 & 1) == 0;
                                    }
                                    if (_21382)
                                    {
                                        _21401 = false;
                                        _21390 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _10092 = _21374 + 8;
                                    int2 _10886 = int2(_84.get_width(), _84.get_height());
                                    int _10887 = _10886.x;
                                    uint4 _10901 = uint4((_84.read(uint2(int2(spvSMod(_10092, _10887), _10092 / _10887)), 0) * 255.0) + float4(0.5));
                                    int _10852 = _21374 + 9;
                                    int2 _10933 = int2(_84.get_width(), _84.get_height());
                                    int _10934 = _10933.x;
                                    uint4 _10948 = uint4((_84.read(uint2(int2(spvSMod(_10852, _10934), _10852 / _10934)), 0) * 255.0) + float4(0.5));
                                    int _10838 = _21374 + 10;
                                    int2 _10990 = int2(_84.get_width(), _84.get_height());
                                    int _10991 = _10990.x;
                                    uint4 _11005 = uint4((_84.read(uint2(int2(spvSMod(_10838, _10991), _10838 / _10991)), 0) * 255.0) + float4(0.5));
                                    int _10956 = _21374 + 11;
                                    int2 _11037 = int2(_84.get_width(), _84.get_height());
                                    int _11038 = _11037.x;
                                    uint4 _11052 = uint4((_84.read(uint2(int2(spvSMod(_10956, _11038), _10956 / _11038)), 0) * 255.0) + float4(0.5));
                                    float4 _10844 = float4(as_type<float>(((_10901.x | (_10901.y << 8u)) | (_10901.z << 16u)) | (_10901.w << 24u)), as_type<float>(((_10948.x | (_10948.y << 8u)) | (_10948.z << 16u)) | (_10948.w << 24u)), as_type<float>(((_11005.x | (_11005.y << 8u)) | (_11005.z << 16u)) | (_11005.w << 24u)), as_type<float>(((_11052.x | (_11052.y << 8u)) | (_11052.z << 16u)) | (_11052.w << 24u)));
                                    int _10095 = _21374 + 12;
                                    int2 _11108 = int2(_84.get_width(), _84.get_height());
                                    int _11109 = _11108.x;
                                    uint4 _11123 = uint4((_84.read(uint2(int2(spvSMod(_10095, _11109), _10095 / _11109)), 0) * 255.0) + float4(0.5));
                                    int _11074 = _21374 + 13;
                                    int2 _11155 = int2(_84.get_width(), _84.get_height());
                                    int _11156 = _11155.x;
                                    uint4 _11170 = uint4((_84.read(uint2(int2(spvSMod(_11074, _11156), _11074 / _11156)), 0) * 255.0) + float4(0.5));
                                    int _11060 = _21374 + 14;
                                    int2 _11212 = int2(_84.get_width(), _84.get_height());
                                    int _11213 = _11212.x;
                                    uint4 _11227 = uint4((_84.read(uint2(int2(spvSMod(_11060, _11213), _11060 / _11213)), 0) * 255.0) + float4(0.5));
                                    int _11178 = _21374 + 15;
                                    int2 _11259 = int2(_84.get_width(), _84.get_height());
                                    int _11260 = _11259.x;
                                    uint4 _11274 = uint4((_84.read(uint2(int2(spvSMod(_11178, _11260), _11178 / _11260)), 0) * 255.0) + float4(0.5));
                                    bool _21378;
                                    do
                                    {
                                        bool _11291 = any(_10173 < _10844.xy);
                                        bool _11300;
                                        if (!_11291)
                                        {
                                            _11300 = any(_10173 >= _10844.zw);
                                        }
                                        else
                                        {
                                            _11300 = _11291;
                                        }
                                        if (_11300)
                                        {
                                            _21378 = false;
                                            break;
                                        }
                                        float2 _11308 = (_10844.zw - _10844.xy) * 0.5;
                                        float2 _11314 = _10173 - (_10844.xy + _11308);
                                        float _21377;
                                        if (_11314.y < 0.0)
                                        {
                                            _21377 = (_11314.x < 0.0) ? as_type<float>(((_11123.x | (_11123.y << 8u)) | (_11123.z << 16u)) | (_11123.w << 24u)) : as_type<float>(((_11170.x | (_11170.y << 8u)) | (_11170.z << 16u)) | (_11170.w << 24u));
                                        }
                                        else
                                        {
                                            _21377 = (_11314.x < 0.0) ? as_type<float>(((_11274.x | (_11274.y << 8u)) | (_11274.z << 16u)) | (_11274.w << 24u)) : as_type<float>(((_11227.x | (_11227.y << 8u)) | (_11227.z << 16u)) | (_11227.w << 24u));
                                        }
                                        float2 _11352 = fast::max((abs(_11314) - _11308) + float2(_21377), float2(0.0));
                                        _21378 = dot(_11352, _11352) <= (_21377 * _21377);
                                        break;
                                    } while(false);
                                    if (!_21378)
                                    {
                                        _21401 = false;
                                        _21390 = true;
                                        break;
                                    }
                                }
                                int2 _11387 = int2(_84.get_width(), _84.get_height());
                                int _11388 = _11387.x;
                                uint4 _11402 = uint4((_84.read(uint2(int2(spvSMod(_21374, _11388), _21374 / _11388)), 0) * 255.0) + float4(0.5));
                                _21374 = int(((_11402.x | (_11402.y << 8u)) | (_11402.z << 16u)) | (_11402.w << 24u));
                                continue;
                            }
                            else
                            {
                                _21401 = _21403;
                                _21390 = false;
                                break;
                            }
                        }
                        if (_21390)
                        {
                            _21400 = _21401;
                            break;
                        }
                        _21400 = true;
                        break;
                    } while(false);
                    if (_21400)
                    {
                        _21704 = _21373 + 0.25;
                    }
                    else
                    {
                        _21704 = _21373;
                    }
                }
                _21440 = _21373;
                break;
            } while(false);
            float _1572 = fast::min(_1562, _21440);
            if (_1572 <= 0.0)
            {
                discard_fragment();
            }
            int _1580 = in.m_474 + 2;
            int2 _11428 = int2(_84.get_width(), _84.get_height());
            int _11429 = _11428.x;
            uint4 _11443 = uint4((_84.read(uint2(int2(spvSMod(_1580, _11429), _1580 / _11429)), 0) * 255.0) + float4(0.5));
            int _1583 = int(((_11443.x | (_11443.y << 8u)) | (_11443.z << 16u)) | (_11443.w << 24u));
            float4 _21452;
            do
            {
                int2 _11645 = int2(_84.get_width(), _84.get_height());
                int _11646 = _11645.x;
                uint4 _11660 = uint4((_84.read(uint2(int2(spvSMod(_1583, _11646), _1583 / _11646)), 0) * 255.0) + float4(0.5));
                int _11475 = int(((_11660.x | (_11660.y << 8u)) | (_11660.z << 16u)) | (_11660.w << 24u));
                if (_11475 == 0)
                {
                    int _11480 = _1583 + 1;
                    int2 _11674 = int2(_84.get_width(), _84.get_height());
                    int _11675 = _11674.x;
                    _21452 = float4(uint4((_84.read(uint2(int2(spvSMod(_11480, _11675), _11480 / _11675)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _11485 = _1583 + 1;
                int2 _11731 = int2(_84.get_width(), _84.get_height());
                int _11732 = _11731.x;
                uint4 _11746 = uint4((_84.read(uint2(int2(spvSMod(_11485, _11732), _11485 / _11732)), 0) * 255.0) + float4(0.5));
                int _11697 = _1583 + 2;
                int2 _11778 = int2(_84.get_width(), _84.get_height());
                int _11779 = _11778.x;
                uint4 _11793 = uint4((_84.read(uint2(int2(spvSMod(_11697, _11779), _11697 / _11779)), 0) * 255.0) + float4(0.5));
                float2 _11487 = in.m_303 - float2(as_type<float>(((_11746.x | (_11746.y << 8u)) | (_11746.z << 16u)) | (_11746.w << 24u)), as_type<float>(((_11793.x | (_11793.y << 8u)) | (_11793.z << 16u)) | (_11793.w << 24u)));
                int _11489 = _1583 + 3;
                int2 _11835 = int2(_84.get_width(), _84.get_height());
                int _11836 = _11835.x;
                uint4 _11850 = uint4((_84.read(uint2(int2(spvSMod(_11489, _11836), _11489 / _11836)), 0) * 255.0) + float4(0.5));
                float _11809 = as_type<float>(((_11850.x | (_11850.y << 8u)) | (_11850.z << 16u)) | (_11850.w << 24u));
                int _11801 = _1583 + 4;
                int2 _11882 = int2(_84.get_width(), _84.get_height());
                int _11883 = _11882.x;
                uint4 _11897 = uint4((_84.read(uint2(int2(spvSMod(_11801, _11883), _11801 / _11883)), 0) * 255.0) + float4(0.5));
                float _21441;
                if (_11475 == 1)
                {
                    _21441 = dot(_11487, float2(_11809, as_type<float>(((_11897.x | (_11897.y << 8u)) | (_11897.z << 16u)) | (_11897.w << 24u))));
                }
                else
                {
                    float _21442;
                    if (_11475 == 2)
                    {
                        _21442 = length(_11487) * _11809;
                    }
                    else
                    {
                        _21442 = fract(((precise::atan2(_11487.y, _11487.x) * 0.15915493667125701904296875) + 0.5) - _11809);
                    }
                    _21441 = _21442;
                }
                int _11521 = _1583 + 5;
                int2 _11923 = int2(_84.get_width(), _84.get_height());
                int _11924 = _11923.x;
                uint4 _11938 = uint4((_84.read(uint2(int2(spvSMod(_11521, _11924), _11521 / _11924)), 0) * 255.0) + float4(0.5));
                int _11523 = int(((_11938.x | (_11938.y << 8u)) | (_11938.z << 16u)) | (_11938.w << 24u));
                float _21443;
                if (_11523 == 1)
                {
                    _21443 = fract(_21441);
                }
                else
                {
                    _21443 = _21441;
                }
                float _21444;
                if (_11523 == 2)
                {
                    _21444 = 1.0 - abs(mod(_21443, 2.0) - 1.0);
                }
                else
                {
                    _21444 = _21443;
                }
                int _11540 = _1583 + 6;
                int2 _11964 = int2(_84.get_width(), _84.get_height());
                int _11965 = _11964.x;
                uint4 _11979 = uint4((_84.read(uint2(int2(spvSMod(_11540, _11965), _11540 / _11965)), 0) * 255.0) + float4(0.5));
                int _11542 = int(((_11979.x | (_11979.y << 8u)) | (_11979.z << 16u)) | (_11979.w << 24u));
                int _11544 = _1583 + 7;
                if (_11542 == 0)
                {
                    _21452 = float4(0.0);
                    break;
                }
                if ((_11542 == 1) || (_21444 <= 0.0))
                {
                    int _11556 = _1583 + 8;
                    int2 _11993 = int2(_84.get_width(), _84.get_height());
                    int _11994 = _11993.x;
                    _21452 = float4(uint4((_84.read(uint2(int2(spvSMod(_11556, _11994), _11556 / _11994)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_21444 >= 1.0)
                {
                    int _11566 = (_11544 + (2 * _11542)) - 1;
                    int2 _12022 = int2(_84.get_width(), _84.get_height());
                    int _12023 = _12022.x;
                    _21452 = float4(uint4((_84.read(uint2(int2(spvSMod(_11566, _12023), _11566 / _12023)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _21447;
                _21447 = _11544;
                int _21445 = 1;
                for (;;)
                {
                    bool _11574 = _21445 < (_11542 - 1);
                    bool _11582;
                    if (_11574)
                    {
                        int _11578 = _21447 + 2;
                        int2 _12069 = int2(_84.get_width(), _84.get_height());
                        int _12070 = _12069.x;
                        uint4 _12084 = uint4((_84.read(uint2(int2(spvSMod(_11578, _12070), _11578 / _12070)), 0) * 255.0) + float4(0.5));
                        _11582 = _21444 > as_type<float>(((_12084.x | (_12084.y << 8u)) | (_12084.z << 16u)) | (_12084.w << 24u));
                    }
                    else
                    {
                        _11582 = _11574;
                    }
                    if (_11582)
                    {
                        _21447 += 2;
                        _21445++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _12116 = int2(_84.get_width(), _84.get_height());
                int _12117 = _12116.x;
                uint4 _12131 = uint4((_84.read(uint2(int2(spvSMod(_21447, _12117), _21447 / _12117)), 0) * 255.0) + float4(0.5));
                float _12090 = as_type<float>(((_12131.x | (_12131.y << 8u)) | (_12131.z << 16u)) | (_12131.w << 24u));
                int _11593 = _21447 + 2;
                int2 _12163 = int2(_84.get_width(), _84.get_height());
                int _12164 = _12163.x;
                uint4 _12178 = uint4((_84.read(uint2(int2(spvSMod(_11593, _12164), _11593 / _12164)), 0) * 255.0) + float4(0.5));
                float _12137 = as_type<float>(((_12178.x | (_12178.y << 8u)) | (_12178.z << 16u)) | (_12178.w << 24u));
                int _11596 = _21447 + 1;
                int2 _12192 = int2(_84.get_width(), _84.get_height());
                int _12193 = _12192.x;
                int _11599 = _21447 + 3;
                int2 _12221 = int2(_84.get_width(), _84.get_height());
                int _12222 = _12221.x;
                float _21450;
                if (_12137 > _12090)
                {
                    _21450 = fast::clamp((_21444 - _12090) / (_12137 - _12090), 0.0, 1.0);
                }
                else
                {
                    _21450 = 0.0;
                }
                _21452 = mix(float4(uint4((_84.read(uint2(int2(spvSMod(_11596, _12193), _11596 / _12193)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_84.read(uint2(int2(spvSMod(_11599, _12222), _11599 / _12222)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21450));
                break;
            } while(false);
            int _1588 = in.m_474 + 14;
            int2 _12292 = int2(_84.get_width(), _84.get_height());
            int _12293 = _12292.x;
            uint4 _12307 = uint4((_84.read(uint2(int2(spvSMod(_1588, _12293), _1588 / _12293)), 0) * 255.0) + float4(0.5));
            int _12258 = in.m_474 + 15;
            int2 _12339 = int2(_84.get_width(), _84.get_height());
            int _12340 = _12339.x;
            uint4 _12354 = uint4((_84.read(uint2(int2(spvSMod(_12258, _12340), _12258 / _12340)), 0) * 255.0) + float4(0.5));
            int _12244 = in.m_474 + 16;
            int2 _12396 = int2(_84.get_width(), _84.get_height());
            int _12397 = _12396.x;
            uint4 _12411 = uint4((_84.read(uint2(int2(spvSMod(_12244, _12397), _12244 / _12397)), 0) * 255.0) + float4(0.5));
            int _12362 = in.m_474 + 17;
            int2 _12443 = int2(_84.get_width(), _84.get_height());
            int _12444 = _12443.x;
            uint4 _12458 = uint4((_84.read(uint2(int2(spvSMod(_12362, _12444), _12362 / _12444)), 0) * 255.0) + float4(0.5));
            float4 _12250 = float4(as_type<float>(((_12307.x | (_12307.y << 8u)) | (_12307.z << 16u)) | (_12307.w << 24u)), as_type<float>(((_12354.x | (_12354.y << 8u)) | (_12354.z << 16u)) | (_12354.w << 24u)), as_type<float>(((_12411.x | (_12411.y << 8u)) | (_12411.z << 16u)) | (_12411.w << 24u)), as_type<float>(((_12458.x | (_12458.y << 8u)) | (_12458.z << 16u)) | (_12458.w << 24u)));
            float2 _1600 = _9665.zw - _9665.xy;
            float4 _21455;
            if (_1518)
            {
                float4 _21454;
                do
                {
                    float2 _12505 = fast::max(_1600, float2(9.9999997473787516355514526367188e-05));
                    int _12513 = in.m_474 + 39;
                    int2 _12746 = int2(_84.get_width(), _84.get_height());
                    int _12747 = _12746.x;
                    uint4 _12761 = uint4((_84.read(uint2(int2(spvSMod(_12513, _12747), _12513 / _12747)), 0) * 255.0) + float4(0.5));
                    int _12712 = in.m_474 + 40;
                    int2 _12793 = int2(_84.get_width(), _84.get_height());
                    int _12794 = _12793.x;
                    uint4 _12808 = uint4((_84.read(uint2(int2(spvSMod(_12712, _12794), _12712 / _12794)), 0) * 255.0) + float4(0.5));
                    float2 _12520 = (_1541 / _12505) - (float2(as_type<float>(((_12761.x | (_12761.y << 8u)) | (_12761.z << 16u)) | (_12761.w << 24u)), as_type<float>(((_12808.x | (_12808.y << 8u)) | (_12808.z << 16u)) | (_12808.w << 24u))) / fast::max(_12505, float2(1.0)));
                    bool _12523 = any(_12520 < float2(0.0));
                    bool _12530;
                    if (!_12523)
                    {
                        _12530 = any(_12520 > float2(1.0));
                    }
                    else
                    {
                        _12530 = _12523;
                    }
                    if (_12530)
                    {
                        _21454 = float4(0.0);
                        break;
                    }
                    float4 _12540 = _973.sample(_973Smplr, mix(_12250.xy, _12250.zw, _12520));
                    int _12542 = in.m_474 + 18;
                    int2 _12834 = int2(_84.get_width(), _84.get_height());
                    int _12835 = _12834.x;
                    uint4 _12849 = uint4((_84.read(uint2(int2(spvSMod(_12542, _12835), _12542 / _12835)), 0) * 255.0) + float4(0.5));
                    if (int(((_12849.x | (_12849.y << 8u)) | (_12849.z << 16u)) | (_12849.w << 24u)) == 0)
                    {
                        _21454 = _12540;
                        break;
                    }
                    float _12550 = _12540.w;
                    float3 _21453;
                    if (_12550 > 9.9999997473787516355514526367188e-05)
                    {
                        _21453 = _12540.xyz / float3(_12550);
                    }
                    else
                    {
                        _21453 = float3(0.0);
                    }
                    int _12563 = in.m_474 + 19;
                    int2 _12881 = int2(_84.get_width(), _84.get_height());
                    int _12882 = _12881.x;
                    uint4 _12896 = uint4((_84.read(uint2(int2(spvSMod(_12563, _12882), _12563 / _12882)), 0) * 255.0) + float4(0.5));
                    int _12571 = in.m_474 + 20;
                    int2 _12928 = int2(_84.get_width(), _84.get_height());
                    int _12929 = _12928.x;
                    uint4 _12943 = uint4((_84.read(uint2(int2(spvSMod(_12571, _12929), _12571 / _12929)), 0) * 255.0) + float4(0.5));
                    int _12578 = in.m_474 + 21;
                    int2 _12975 = int2(_84.get_width(), _84.get_height());
                    int _12976 = _12975.x;
                    uint4 _12990 = uint4((_84.read(uint2(int2(spvSMod(_12578, _12976), _12578 / _12976)), 0) * 255.0) + float4(0.5));
                    int _12585 = in.m_474 + 22;
                    int2 _13022 = int2(_84.get_width(), _84.get_height());
                    int _13023 = _13022.x;
                    uint4 _13037 = uint4((_84.read(uint2(int2(spvSMod(_12585, _13023), _12585 / _13023)), 0) * 255.0) + float4(0.5));
                    int _12591 = in.m_474 + 23;
                    int2 _13069 = int2(_84.get_width(), _84.get_height());
                    int _13070 = _13069.x;
                    uint4 _13084 = uint4((_84.read(uint2(int2(spvSMod(_12591, _13070), _12591 / _13070)), 0) * 255.0) + float4(0.5));
                    int _12595 = in.m_474 + 24;
                    int2 _13116 = int2(_84.get_width(), _84.get_height());
                    int _13117 = _13116.x;
                    uint4 _13131 = uint4((_84.read(uint2(int2(spvSMod(_12595, _13117), _12595 / _13117)), 0) * 255.0) + float4(0.5));
                    int _12601 = in.m_474 + 25;
                    int2 _13163 = int2(_84.get_width(), _84.get_height());
                    int _13164 = _13163.x;
                    uint4 _13178 = uint4((_84.read(uint2(int2(spvSMod(_12601, _13164), _12601 / _13164)), 0) * 255.0) + float4(0.5));
                    int _12608 = in.m_474 + 26;
                    int2 _13210 = int2(_84.get_width(), _84.get_height());
                    int _13211 = _13210.x;
                    uint4 _13225 = uint4((_84.read(uint2(int2(spvSMod(_12608, _13211), _12608 / _13211)), 0) * 255.0) + float4(0.5));
                    int _12615 = in.m_474 + 27;
                    int2 _13257 = int2(_84.get_width(), _84.get_height());
                    int _13258 = _13257.x;
                    uint4 _13272 = uint4((_84.read(uint2(int2(spvSMod(_12615, _13258), _12615 / _13258)), 0) * 255.0) + float4(0.5));
                    int _12621 = in.m_474 + 28;
                    int2 _13304 = int2(_84.get_width(), _84.get_height());
                    int _13305 = _13304.x;
                    uint4 _13319 = uint4((_84.read(uint2(int2(spvSMod(_12621, _13305), _12621 / _13305)), 0) * 255.0) + float4(0.5));
                    int _12625 = in.m_474 + 29;
                    int2 _13351 = int2(_84.get_width(), _84.get_height());
                    int _13352 = _13351.x;
                    uint4 _13366 = uint4((_84.read(uint2(int2(spvSMod(_12625, _13352), _12625 / _13352)), 0) * 255.0) + float4(0.5));
                    int _12631 = in.m_474 + 30;
                    int2 _13398 = int2(_84.get_width(), _84.get_height());
                    int _13399 = _13398.x;
                    uint4 _13413 = uint4((_84.read(uint2(int2(spvSMod(_12631, _13399), _12631 / _13399)), 0) * 255.0) + float4(0.5));
                    int _12638 = in.m_474 + 31;
                    int2 _13445 = int2(_84.get_width(), _84.get_height());
                    int _13446 = _13445.x;
                    uint4 _13460 = uint4((_84.read(uint2(int2(spvSMod(_12638, _13446), _12638 / _13446)), 0) * 255.0) + float4(0.5));
                    int _12645 = in.m_474 + 32;
                    int2 _13492 = int2(_84.get_width(), _84.get_height());
                    int _13493 = _13492.x;
                    uint4 _13507 = uint4((_84.read(uint2(int2(spvSMod(_12645, _13493), _12645 / _13493)), 0) * 255.0) + float4(0.5));
                    int _12651 = in.m_474 + 33;
                    int2 _13539 = int2(_84.get_width(), _84.get_height());
                    int _13540 = _13539.x;
                    uint4 _13554 = uint4((_84.read(uint2(int2(spvSMod(_12651, _13540), _12651 / _13540)), 0) * 255.0) + float4(0.5));
                    int _12655 = in.m_474 + 34;
                    int2 _13586 = int2(_84.get_width(), _84.get_height());
                    int _13587 = _13586.x;
                    uint4 _13601 = uint4((_84.read(uint2(int2(spvSMod(_12655, _13587), _12655 / _13587)), 0) * 255.0) + float4(0.5));
                    int _12661 = in.m_474 + 35;
                    int2 _13633 = int2(_84.get_width(), _84.get_height());
                    int _13634 = _13633.x;
                    uint4 _13648 = uint4((_84.read(uint2(int2(spvSMod(_12661, _13634), _12661 / _13634)), 0) * 255.0) + float4(0.5));
                    int _12668 = in.m_474 + 36;
                    int2 _13680 = int2(_84.get_width(), _84.get_height());
                    int _13681 = _13680.x;
                    uint4 _13695 = uint4((_84.read(uint2(int2(spvSMod(_12668, _13681), _12668 / _13681)), 0) * 255.0) + float4(0.5));
                    int _12675 = in.m_474 + 37;
                    int2 _13727 = int2(_84.get_width(), _84.get_height());
                    int _13728 = _13727.x;
                    uint4 _13742 = uint4((_84.read(uint2(int2(spvSMod(_12675, _13728), _12675 / _13728)), 0) * 255.0) + float4(0.5));
                    int _12681 = in.m_474 + 38;
                    int2 _13774 = int2(_84.get_width(), _84.get_height());
                    int _13775 = _13774.x;
                    uint4 _13789 = uint4((_84.read(uint2(int2(spvSMod(_12681, _13775), _12681 / _13775)), 0) * 255.0) + float4(0.5));
                    float4 _12688 = float4(((((as_type<float>(((_12896.x | (_12896.y << 8u)) | (_12896.z << 16u)) | (_12896.w << 24u)) * _21453.x) + (as_type<float>(((_12943.x | (_12943.y << 8u)) | (_12943.z << 16u)) | (_12943.w << 24u)) * _21453.y)) + (as_type<float>(((_12990.x | (_12990.y << 8u)) | (_12990.z << 16u)) | (_12990.w << 24u)) * _21453.z)) + (as_type<float>(((_13037.x | (_13037.y << 8u)) | (_13037.z << 16u)) | (_13037.w << 24u)) * _12550)) + as_type<float>(((_13084.x | (_13084.y << 8u)) | (_13084.z << 16u)) | (_13084.w << 24u)), ((((as_type<float>(((_13131.x | (_13131.y << 8u)) | (_13131.z << 16u)) | (_13131.w << 24u)) * _21453.x) + (as_type<float>(((_13178.x | (_13178.y << 8u)) | (_13178.z << 16u)) | (_13178.w << 24u)) * _21453.y)) + (as_type<float>(((_13225.x | (_13225.y << 8u)) | (_13225.z << 16u)) | (_13225.w << 24u)) * _21453.z)) + (as_type<float>(((_13272.x | (_13272.y << 8u)) | (_13272.z << 16u)) | (_13272.w << 24u)) * _12550)) + as_type<float>(((_13319.x | (_13319.y << 8u)) | (_13319.z << 16u)) | (_13319.w << 24u)), ((((as_type<float>(((_13366.x | (_13366.y << 8u)) | (_13366.z << 16u)) | (_13366.w << 24u)) * _21453.x) + (as_type<float>(((_13413.x | (_13413.y << 8u)) | (_13413.z << 16u)) | (_13413.w << 24u)) * _21453.y)) + (as_type<float>(((_13460.x | (_13460.y << 8u)) | (_13460.z << 16u)) | (_13460.w << 24u)) * _21453.z)) + (as_type<float>(((_13507.x | (_13507.y << 8u)) | (_13507.z << 16u)) | (_13507.w << 24u)) * _12550)) + as_type<float>(((_13554.x | (_13554.y << 8u)) | (_13554.z << 16u)) | (_13554.w << 24u)), ((((as_type<float>(((_13601.x | (_13601.y << 8u)) | (_13601.z << 16u)) | (_13601.w << 24u)) * _21453.x) + (as_type<float>(((_13648.x | (_13648.y << 8u)) | (_13648.z << 16u)) | (_13648.w << 24u)) * _21453.y)) + (as_type<float>(((_13695.x | (_13695.y << 8u)) | (_13695.z << 16u)) | (_13695.w << 24u)) * _21453.z)) + (as_type<float>(((_13742.x | (_13742.y << 8u)) | (_13742.z << 16u)) | (_13742.w << 24u)) * _12550)) + as_type<float>(((_13789.x | (_13789.y << 8u)) | (_13789.z << 16u)) | (_13789.w << 24u)));
                    float4 _12691 = fast::clamp(_12688, float4(0.0), float4(1.0));
                    float _12695 = _12691.w;
                    _21454 = float4(_12691.xyz * _12695, _12695);
                    break;
                } while(false);
                _21455 = _21454;
            }
            else
            {
                _21455 = _973.sample(_973Smplr, mix(_12250.xy, _12250.zw, _1541 / _1600));
            }
            float4 _21472;
            if (_1513)
            {
                _21472 = _21452 * _21455;
            }
            else
            {
                if (!_1515)
                {
                    int _1648 = in.m_474 + 3;
                    int2 _13821 = int2(_84.get_width(), _84.get_height());
                    int _13822 = _13821.x;
                    uint4 _13836 = uint4((_84.read(uint2(int2(spvSMod(_1648, _13822), _1648 / _13822)), 0) * 255.0) + float4(0.5));
                    float _1652 = as_type<float>(((_13836.x | (_13836.y << 8u)) | (_13836.z << 16u)) | (_13836.w << 24u)) * _1572;
                    out.m_1281 = float4((_21452.xyz * _21455.xyz) * _1652, (_21452.w * _21455.w) * _1652);
                    break;
                }
                float4 _20752 = _21452;
                _20752.w = _21452.w * _21455.w;
                _21472 = _20752;
            }
            int _1677 = in.m_474 + 3;
            int2 _13868 = int2(_84.get_width(), _84.get_height());
            int _13869 = _13868.x;
            uint4 _13883 = uint4((_84.read(uint2(int2(spvSMod(_1677, _13869), _1677 / _13869)), 0) * 255.0) + float4(0.5));
            out.m_1281 = float4(_21472.xyz, (_21472.w * as_type<float>(((_13883.x | (_13883.y << 8u)) | (_13883.z << 16u)) | (_13883.w << 24u))) * _1572);
            break;
        }
        float _21222;
        _21222 = 0.0;
        bool _21284;
        float _21674;
        bool _21287;
        for (int _21221 = 0; _21221 < 4; _21287 = _21284, _21222 = _21674, _21221++)
        {
            float2 _1710 = in.m_303 + ((float2(float(_21221 & 1), float(_21221 >> 1)) * 0.5) - float2(0.25));
            bool _21313;
            do
            {
                do
                {
                    int _14098 = in.m_474 + 1;
                    int2 _14247 = int2(_84.get_width(), _84.get_height());
                    int _14248 = _14247.x;
                    uint4 _14262 = uint4((_84.read(uint2(int2(spvSMod(_14098, _14248), _14098 / _14248)), 0) * 255.0) + float4(0.5));
                    int _14100 = int(((_14262.x | (_14262.y << 8u)) | (_14262.z << 16u)) | (_14262.w << 24u));
                    bool _21274;
                    bool _21285;
                    int _21258 = _14100;
                    for (;;)
                    {
                        if (_21258 != 0)
                        {
                            int _14107 = _21258 + 2;
                            int2 _14325 = int2(_84.get_width(), _84.get_height());
                            int _14326 = _14325.x;
                            uint4 _14340 = uint4((_84.read(uint2(int2(spvSMod(_14107, _14326), _14107 / _14326)), 0) * 255.0) + float4(0.5));
                            int _14291 = _21258 + 3;
                            int2 _14372 = int2(_84.get_width(), _84.get_height());
                            int _14373 = _14372.x;
                            uint4 _14387 = uint4((_84.read(uint2(int2(spvSMod(_14291, _14373), _14291 / _14373)), 0) * 255.0) + float4(0.5));
                            int _14274 = _21258 + 4;
                            int2 _14429 = int2(_84.get_width(), _84.get_height());
                            int _14430 = _14429.x;
                            uint4 _14444 = uint4((_84.read(uint2(int2(spvSMod(_14274, _14430), _14274 / _14430)), 0) * 255.0) + float4(0.5));
                            int _14395 = _21258 + 5;
                            int2 _14476 = int2(_84.get_width(), _84.get_height());
                            int _14477 = _14476.x;
                            uint4 _14491 = uint4((_84.read(uint2(int2(spvSMod(_14395, _14477), _14395 / _14477)), 0) * 255.0) + float4(0.5));
                            int _14281 = _21258 + 6;
                            int2 _14533 = int2(_84.get_width(), _84.get_height());
                            int _14534 = _14533.x;
                            uint4 _14548 = uint4((_84.read(uint2(int2(spvSMod(_14281, _14534), _14281 / _14534)), 0) * 255.0) + float4(0.5));
                            int _14499 = _21258 + 7;
                            int2 _14580 = int2(_84.get_width(), _84.get_height());
                            int _14581 = _14580.x;
                            uint4 _14595 = uint4((_84.read(uint2(int2(spvSMod(_14499, _14581), _14499 / _14581)), 0) * 255.0) + float4(0.5));
                            float2 _14283 = ((float2(as_type<float>(((_14340.x | (_14340.y << 8u)) | (_14340.z << 16u)) | (_14340.w << 24u)), as_type<float>(((_14387.x | (_14387.y << 8u)) | (_14387.z << 16u)) | (_14387.w << 24u))) * _1710.x) + (float2(as_type<float>(((_14444.x | (_14444.y << 8u)) | (_14444.z << 16u)) | (_14444.w << 24u)), as_type<float>(((_14491.x | (_14491.y << 8u)) | (_14491.z << 16u)) | (_14491.w << 24u))) * _1710.y)) + float2(as_type<float>(((_14548.x | (_14548.y << 8u)) | (_14548.z << 16u)) | (_14548.w << 24u)), as_type<float>(((_14595.x | (_14595.y << 8u)) | (_14595.z << 16u)) | (_14595.w << 24u)));
                            int _14111 = _21258 + 1;
                            int2 _14621 = int2(_84.get_width(), _84.get_height());
                            int _14622 = _14621.x;
                            uint4 _14636 = uint4((_84.read(uint2(int2(spvSMod(_14111, _14622), _14111 / _14622)), 0) * 255.0) + float4(0.5));
                            if (int(((_14636.x | (_14636.y << 8u)) | (_14636.z << 16u)) | (_14636.w << 24u)) == 1)
                            {
                                int _14117 = _21258 + 9;
                                int2 _14662 = int2(_84.get_width(), _84.get_height());
                                int _14663 = _14662.x;
                                uint4 _14677 = uint4((_84.read(uint2(int2(spvSMod(_14117, _14663), _14117 / _14663)), 0) * 255.0) + float4(0.5));
                                int _14119 = int(((_14677.x | (_14677.y << 8u)) | (_14677.z << 16u)) | (_14677.w << 24u));
                                int _14121 = _21258 + 10;
                                int _21265;
                                _21265 = 0;
                                int _21677;
                                for (int _21263 = _14121; _21263 < (_14121 + (_14119 * 4)); _21265 = _21677, _21263 += 4)
                                {
                                    int2 _14733 = int2(_84.get_width(), _84.get_height());
                                    int _14734 = _14733.x;
                                    uint4 _14748 = uint4((_84.read(uint2(int2(spvSMod(_21263, _14734), _21263 / _14734)), 0) * 255.0) + float4(0.5));
                                    float _14707 = as_type<float>(((_14748.x | (_14748.y << 8u)) | (_14748.z << 16u)) | (_14748.w << 24u));
                                    int _14699 = _21263 + 1;
                                    int2 _14780 = int2(_84.get_width(), _84.get_height());
                                    int _14781 = _14780.x;
                                    uint4 _14795 = uint4((_84.read(uint2(int2(spvSMod(_14699, _14781), _14699 / _14781)), 0) * 255.0) + float4(0.5));
                                    float _14754 = as_type<float>(((_14795.x | (_14795.y << 8u)) | (_14795.z << 16u)) | (_14795.w << 24u));
                                    int _14685 = _21263 + 2;
                                    int2 _14837 = int2(_84.get_width(), _84.get_height());
                                    int _14838 = _14837.x;
                                    uint4 _14852 = uint4((_84.read(uint2(int2(spvSMod(_14685, _14838), _14685 / _14838)), 0) * 255.0) + float4(0.5));
                                    int _14803 = _21263 + 3;
                                    int2 _14884 = int2(_84.get_width(), _84.get_height());
                                    int _14885 = _14884.x;
                                    uint4 _14899 = uint4((_84.read(uint2(int2(spvSMod(_14803, _14885), _14803 / _14885)), 0) * 255.0) + float4(0.5));
                                    float _14858 = as_type<float>(((_14899.x | (_14899.y << 8u)) | (_14899.z << 16u)) | (_14899.w << 24u));
                                    bool _14144 = (_14754 <= _14283.y) != (_14858 <= _14283.y);
                                    bool _14170;
                                    if (_14144)
                                    {
                                        _14170 = (_14707 + (((_14283.y - _14754) * (as_type<float>(((_14852.x | (_14852.y << 8u)) | (_14852.z << 16u)) | (_14852.w << 24u)) - _14707)) / (_14858 - _14754))) > _14283.x;
                                    }
                                    else
                                    {
                                        _14170 = _14144;
                                    }
                                    if (_14170)
                                    {
                                        _21677 = _21265 + ((_14858 > _14754) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _21677 = _21265;
                                    }
                                }
                                int _14186 = _21258 + 8;
                                int2 _14925 = int2(_84.get_width(), _84.get_height());
                                int _14926 = _14925.x;
                                uint4 _14940 = uint4((_84.read(uint2(int2(spvSMod(_14186, _14926), _14186 / _14926)), 0) * 255.0) + float4(0.5));
                                bool _21266;
                                if ((((_14940.x | (_14940.y << 8u)) | (_14940.z << 16u)) | (_14940.w << 24u)) == 0u)
                                {
                                    _21266 = _21265 == 0;
                                }
                                else
                                {
                                    _21266 = (_21265 & 1) == 0;
                                }
                                if (_21266)
                                {
                                    _21285 = false;
                                    _21274 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _14202 = _21258 + 8;
                                int2 _14996 = int2(_84.get_width(), _84.get_height());
                                int _14997 = _14996.x;
                                uint4 _15011 = uint4((_84.read(uint2(int2(spvSMod(_14202, _14997), _14202 / _14997)), 0) * 255.0) + float4(0.5));
                                int _14962 = _21258 + 9;
                                int2 _15043 = int2(_84.get_width(), _84.get_height());
                                int _15044 = _15043.x;
                                uint4 _15058 = uint4((_84.read(uint2(int2(spvSMod(_14962, _15044), _14962 / _15044)), 0) * 255.0) + float4(0.5));
                                int _14948 = _21258 + 10;
                                int2 _15100 = int2(_84.get_width(), _84.get_height());
                                int _15101 = _15100.x;
                                uint4 _15115 = uint4((_84.read(uint2(int2(spvSMod(_14948, _15101), _14948 / _15101)), 0) * 255.0) + float4(0.5));
                                int _15066 = _21258 + 11;
                                int2 _15147 = int2(_84.get_width(), _84.get_height());
                                int _15148 = _15147.x;
                                uint4 _15162 = uint4((_84.read(uint2(int2(spvSMod(_15066, _15148), _15066 / _15148)), 0) * 255.0) + float4(0.5));
                                float4 _14954 = float4(as_type<float>(((_15011.x | (_15011.y << 8u)) | (_15011.z << 16u)) | (_15011.w << 24u)), as_type<float>(((_15058.x | (_15058.y << 8u)) | (_15058.z << 16u)) | (_15058.w << 24u)), as_type<float>(((_15115.x | (_15115.y << 8u)) | (_15115.z << 16u)) | (_15115.w << 24u)), as_type<float>(((_15162.x | (_15162.y << 8u)) | (_15162.z << 16u)) | (_15162.w << 24u)));
                                int _14205 = _21258 + 12;
                                int2 _15218 = int2(_84.get_width(), _84.get_height());
                                int _15219 = _15218.x;
                                uint4 _15233 = uint4((_84.read(uint2(int2(spvSMod(_14205, _15219), _14205 / _15219)), 0) * 255.0) + float4(0.5));
                                int _15184 = _21258 + 13;
                                int2 _15265 = int2(_84.get_width(), _84.get_height());
                                int _15266 = _15265.x;
                                uint4 _15280 = uint4((_84.read(uint2(int2(spvSMod(_15184, _15266), _15184 / _15266)), 0) * 255.0) + float4(0.5));
                                int _15170 = _21258 + 14;
                                int2 _15322 = int2(_84.get_width(), _84.get_height());
                                int _15323 = _15322.x;
                                uint4 _15337 = uint4((_84.read(uint2(int2(spvSMod(_15170, _15323), _15170 / _15323)), 0) * 255.0) + float4(0.5));
                                int _15288 = _21258 + 15;
                                int2 _15369 = int2(_84.get_width(), _84.get_height());
                                int _15370 = _15369.x;
                                uint4 _15384 = uint4((_84.read(uint2(int2(spvSMod(_15288, _15370), _15288 / _15370)), 0) * 255.0) + float4(0.5));
                                bool _21262;
                                do
                                {
                                    bool _15401 = any(_14283 < _14954.xy);
                                    bool _15410;
                                    if (!_15401)
                                    {
                                        _15410 = any(_14283 >= _14954.zw);
                                    }
                                    else
                                    {
                                        _15410 = _15401;
                                    }
                                    if (_15410)
                                    {
                                        _21262 = false;
                                        break;
                                    }
                                    float2 _15418 = (_14954.zw - _14954.xy) * 0.5;
                                    float2 _15424 = _14283 - (_14954.xy + _15418);
                                    float _21261;
                                    if (_15424.y < 0.0)
                                    {
                                        _21261 = (_15424.x < 0.0) ? as_type<float>(((_15233.x | (_15233.y << 8u)) | (_15233.z << 16u)) | (_15233.w << 24u)) : as_type<float>(((_15280.x | (_15280.y << 8u)) | (_15280.z << 16u)) | (_15280.w << 24u));
                                    }
                                    else
                                    {
                                        _21261 = (_15424.x < 0.0) ? as_type<float>(((_15384.x | (_15384.y << 8u)) | (_15384.z << 16u)) | (_15384.w << 24u)) : as_type<float>(((_15337.x | (_15337.y << 8u)) | (_15337.z << 16u)) | (_15337.w << 24u));
                                    }
                                    float2 _15462 = fast::max((abs(_15424) - _15418) + float2(_21261), float2(0.0));
                                    _21262 = dot(_15462, _15462) <= (_21261 * _21261);
                                    break;
                                } while(false);
                                if (!_21262)
                                {
                                    _21285 = false;
                                    _21274 = true;
                                    break;
                                }
                            }
                            int2 _15497 = int2(_84.get_width(), _84.get_height());
                            int _15498 = _15497.x;
                            uint4 _15512 = uint4((_84.read(uint2(int2(spvSMod(_21258, _15498), _21258 / _15498)), 0) * 255.0) + float4(0.5));
                            _21258 = int(((_15512.x | (_15512.y << 8u)) | (_15512.z << 16u)) | (_15512.w << 24u));
                            continue;
                        }
                        else
                        {
                            _21285 = _21287;
                            _21274 = false;
                            break;
                        }
                    }
                    if (_21274)
                    {
                        _21284 = _21285;
                        break;
                    }
                    _21284 = true;
                    break;
                } while(false);
                if (!_21284)
                {
                    _21313 = false;
                    break;
                }
                int _13919 = in.m_474 + 4;
                int2 _15575 = int2(_84.get_width(), _84.get_height());
                int _15576 = _15575.x;
                uint4 _15590 = uint4((_84.read(uint2(int2(spvSMod(_13919, _15576), _13919 / _15576)), 0) * 255.0) + float4(0.5));
                int _15541 = in.m_474 + 5;
                int2 _15622 = int2(_84.get_width(), _84.get_height());
                int _15623 = _15622.x;
                uint4 _15637 = uint4((_84.read(uint2(int2(spvSMod(_15541, _15623), _15541 / _15623)), 0) * 255.0) + float4(0.5));
                int _15524 = in.m_474 + 6;
                int2 _15679 = int2(_84.get_width(), _84.get_height());
                int _15680 = _15679.x;
                uint4 _15694 = uint4((_84.read(uint2(int2(spvSMod(_15524, _15680), _15524 / _15680)), 0) * 255.0) + float4(0.5));
                int _15645 = in.m_474 + 7;
                int2 _15726 = int2(_84.get_width(), _84.get_height());
                int _15727 = _15726.x;
                uint4 _15741 = uint4((_84.read(uint2(int2(spvSMod(_15645, _15727), _15645 / _15727)), 0) * 255.0) + float4(0.5));
                int _15531 = in.m_474 + 8;
                int2 _15783 = int2(_84.get_width(), _84.get_height());
                int _15784 = _15783.x;
                uint4 _15798 = uint4((_84.read(uint2(int2(spvSMod(_15531, _15784), _15531 / _15784)), 0) * 255.0) + float4(0.5));
                int _15749 = in.m_474 + 9;
                int2 _15830 = int2(_84.get_width(), _84.get_height());
                int _15831 = _15830.x;
                uint4 _15845 = uint4((_84.read(uint2(int2(spvSMod(_15749, _15831), _15749 / _15831)), 0) * 255.0) + float4(0.5));
                float2 _15533 = ((float2(as_type<float>(((_15590.x | (_15590.y << 8u)) | (_15590.z << 16u)) | (_15590.w << 24u)), as_type<float>(((_15637.x | (_15637.y << 8u)) | (_15637.z << 16u)) | (_15637.w << 24u))) * _1710.x) + (float2(as_type<float>(((_15694.x | (_15694.y << 8u)) | (_15694.z << 16u)) | (_15694.w << 24u)), as_type<float>(((_15741.x | (_15741.y << 8u)) | (_15741.z << 16u)) | (_15741.w << 24u))) * _1710.y)) + float2(as_type<float>(((_15798.x | (_15798.y << 8u)) | (_15798.z << 16u)) | (_15798.w << 24u)), as_type<float>(((_15845.x | (_15845.y << 8u)) | (_15845.z << 16u)) | (_15845.w << 24u)));
                int2 _15901 = int2(_84.get_width(), _84.get_height());
                int _15902 = _15901.x;
                uint4 _15916 = uint4((_84.read(uint2(int2(spvSMod(_1287, _15902), _1287 / _15902)), 0) * 255.0) + float4(0.5));
                int _15867 = in.m_474 + 11;
                int2 _15948 = int2(_84.get_width(), _84.get_height());
                int _15949 = _15948.x;
                uint4 _15963 = uint4((_84.read(uint2(int2(spvSMod(_15867, _15949), _15867 / _15949)), 0) * 255.0) + float4(0.5));
                int _15853 = in.m_474 + 12;
                int2 _16005 = int2(_84.get_width(), _84.get_height());
                int _16006 = _16005.x;
                uint4 _16020 = uint4((_84.read(uint2(int2(spvSMod(_15853, _16006), _15853 / _16006)), 0) * 255.0) + float4(0.5));
                int _15971 = in.m_474 + 13;
                int2 _16052 = int2(_84.get_width(), _84.get_height());
                int _16053 = _16052.x;
                uint4 _16067 = uint4((_84.read(uint2(int2(spvSMod(_15971, _16053), _15971 / _16053)), 0) * 255.0) + float4(0.5));
                float4 _15859 = float4(as_type<float>(((_15916.x | (_15916.y << 8u)) | (_15916.z << 16u)) | (_15916.w << 24u)), as_type<float>(((_15963.x | (_15963.y << 8u)) | (_15963.z << 16u)) | (_15963.w << 24u)), as_type<float>(((_16020.x | (_16020.y << 8u)) | (_16020.z << 16u)) | (_16020.w << 24u)), as_type<float>(((_16067.x | (_16067.y << 8u)) | (_16067.z << 16u)) | (_16067.w << 24u)));
                if (_1192 == 3)
                {
                    int _13928 = in.m_474 + 16;
                    int _13930 = in.m_474 + 14;
                    int2 _16093 = int2(_84.get_width(), _84.get_height());
                    int _16094 = _16093.x;
                    uint4 _16108 = uint4((_84.read(uint2(int2(spvSMod(_13930, _16094), _13930 / _16094)), 0) * 255.0) + float4(0.5));
                    int _13934 = _13928 + (int(((_16108.x | (_16108.y << 8u)) | (_16108.z << 16u)) | (_16108.w << 24u)) * 4);
                    int _21308;
                    _21308 = 0;
                    int _21699;
                    for (int _21307 = _13928; _21307 < _13934; _21308 = _21699, _21307 += 4)
                    {
                        int2 _16164 = int2(_84.get_width(), _84.get_height());
                        int _16165 = _16164.x;
                        uint4 _16179 = uint4((_84.read(uint2(int2(spvSMod(_21307, _16165), _21307 / _16165)), 0) * 255.0) + float4(0.5));
                        float _16138 = as_type<float>(((_16179.x | (_16179.y << 8u)) | (_16179.z << 16u)) | (_16179.w << 24u));
                        int _16130 = _21307 + 1;
                        int2 _16211 = int2(_84.get_width(), _84.get_height());
                        int _16212 = _16211.x;
                        uint4 _16226 = uint4((_84.read(uint2(int2(spvSMod(_16130, _16212), _16130 / _16212)), 0) * 255.0) + float4(0.5));
                        float _16185 = as_type<float>(((_16226.x | (_16226.y << 8u)) | (_16226.z << 16u)) | (_16226.w << 24u));
                        int _16116 = _21307 + 2;
                        int2 _16268 = int2(_84.get_width(), _84.get_height());
                        int _16269 = _16268.x;
                        uint4 _16283 = uint4((_84.read(uint2(int2(spvSMod(_16116, _16269), _16116 / _16269)), 0) * 255.0) + float4(0.5));
                        int _16234 = _21307 + 3;
                        int2 _16315 = int2(_84.get_width(), _84.get_height());
                        int _16316 = _16315.x;
                        uint4 _16330 = uint4((_84.read(uint2(int2(spvSMod(_16234, _16316), _16234 / _16316)), 0) * 255.0) + float4(0.5));
                        float _16289 = as_type<float>(((_16330.x | (_16330.y << 8u)) | (_16330.z << 16u)) | (_16330.w << 24u));
                        bool _13955 = (_16185 <= _15533.y) != (_16289 <= _15533.y);
                        bool _13981;
                        if (_13955)
                        {
                            _13981 = (_16138 + (((_15533.y - _16185) * (as_type<float>(((_16283.x | (_16283.y << 8u)) | (_16283.z << 16u)) | (_16283.w << 24u)) - _16138)) / (_16289 - _16185))) > _15533.x;
                        }
                        else
                        {
                            _13981 = _13955;
                        }
                        if (_13981)
                        {
                            _21699 = _21308 + ((_16289 > _16185) ? 1 : (-1));
                        }
                        else
                        {
                            _21699 = _21308;
                        }
                    }
                    int _13997 = in.m_474 + 15;
                    int2 _16356 = int2(_84.get_width(), _84.get_height());
                    int _16357 = _16356.x;
                    uint4 _16371 = uint4((_84.read(uint2(int2(spvSMod(_13997, _16357), _13997 / _16357)), 0) * 255.0) + float4(0.5));
                    bool _21309;
                    if ((((_16371.x | (_16371.y << 8u)) | (_16371.z << 16u)) | (_16371.w << 24u)) == 0u)
                    {
                        _21309 = _21308 != 0;
                    }
                    else
                    {
                        _21309 = (_21308 & 1) != 0;
                    }
                    _21313 = _21309;
                    break;
                }
                if (_1519 || _1194)
                {
                    bool _14026 = all(_15533 >= _15859.xy);
                    bool _14034;
                    if (_14026)
                    {
                        _14034 = all(_15533 < _15859.zw);
                    }
                    else
                    {
                        _14034 = _14026;
                    }
                    _21313 = _14034;
                    break;
                }
                int _14037 = in.m_474 + 14;
                int2 _16427 = int2(_84.get_width(), _84.get_height());
                int _16428 = _16427.x;
                uint4 _16442 = uint4((_84.read(uint2(int2(spvSMod(_14037, _16428), _14037 / _16428)), 0) * 255.0) + float4(0.5));
                float _16401 = as_type<float>(((_16442.x | (_16442.y << 8u)) | (_16442.z << 16u)) | (_16442.w << 24u));
                int _16393 = in.m_474 + 15;
                int2 _16474 = int2(_84.get_width(), _84.get_height());
                int _16475 = _16474.x;
                uint4 _16489 = uint4((_84.read(uint2(int2(spvSMod(_16393, _16475), _16393 / _16475)), 0) * 255.0) + float4(0.5));
                float _16448 = as_type<float>(((_16489.x | (_16489.y << 8u)) | (_16489.z << 16u)) | (_16489.w << 24u));
                int _16379 = in.m_474 + 16;
                int2 _16531 = int2(_84.get_width(), _84.get_height());
                int _16532 = _16531.x;
                uint4 _16546 = uint4((_84.read(uint2(int2(spvSMod(_16379, _16532), _16379 / _16532)), 0) * 255.0) + float4(0.5));
                float _16505 = as_type<float>(((_16546.x | (_16546.y << 8u)) | (_16546.z << 16u)) | (_16546.w << 24u));
                int _16497 = in.m_474 + 17;
                int2 _16578 = int2(_84.get_width(), _84.get_height());
                int _16579 = _16578.x;
                uint4 _16593 = uint4((_84.read(uint2(int2(spvSMod(_16497, _16579), _16497 / _16579)), 0) * 255.0) + float4(0.5));
                float _16552 = as_type<float>(((_16593.x | (_16593.y << 8u)) | (_16593.z << 16u)) | (_16593.w << 24u));
                bool _21302;
                do
                {
                    bool _16610 = any(_15533 < _15859.xy);
                    bool _16619;
                    if (!_16610)
                    {
                        _16619 = any(_15533 >= _15859.zw);
                    }
                    else
                    {
                        _16619 = _16610;
                    }
                    if (_16619)
                    {
                        _21302 = false;
                        break;
                    }
                    float2 _16627 = (_15859.zw - _15859.xy) * 0.5;
                    float2 _16633 = _15533 - (_15859.xy + _16627);
                    float _21301;
                    if (_16633.y < 0.0)
                    {
                        _21301 = (_16633.x < 0.0) ? _16401 : _16448;
                    }
                    else
                    {
                        _21301 = (_16633.x < 0.0) ? _16552 : _16505;
                    }
                    float2 _16671 = fast::max((abs(_16633) - _16627) + float2(_21301), float2(0.0));
                    _21302 = dot(_16671, _16671) <= (_21301 * _21301);
                    break;
                } while(false);
                if (!_21302)
                {
                    _21313 = false;
                    break;
                }
                if (_1192 != 2)
                {
                    _21313 = true;
                    break;
                }
                int _14051 = in.m_474 + 18;
                int2 _16712 = int2(_84.get_width(), _84.get_height());
                int _16713 = _16712.x;
                uint4 _16727 = uint4((_84.read(uint2(int2(spvSMod(_14051, _16713), _14051 / _16713)), 0) * 255.0) + float4(0.5));
                float _16686 = as_type<float>(((_16727.x | (_16727.y << 8u)) | (_16727.z << 16u)) | (_16727.w << 24u));
                float _14056 = -_16686;
                float4 _14060 = _15859 + float4(_16686, _16686, _14056, _14056);
                float4 _14066 = fast::max(float4(_16401, _16448, _16505, _16552) - float4(_16686), float4(0.0));
                bool _21306;
                do
                {
                    float2 _16742 = _14060.xy;
                    bool _16744 = any(_15533 < _16742);
                    bool _16753;
                    if (!_16744)
                    {
                        _16753 = any(_15533 >= _14060.zw);
                    }
                    else
                    {
                        _16753 = _16744;
                    }
                    if (_16753)
                    {
                        _21306 = false;
                        break;
                    }
                    float2 _16761 = (_14060.zw - _16742) * 0.5;
                    float2 _16767 = _15533 - (_16742 + _16761);
                    float _21305;
                    if (_16767.y < 0.0)
                    {
                        float _21304;
                        if (_16767.x < 0.0)
                        {
                            _21304 = _14066.x;
                        }
                        else
                        {
                            _21304 = _14066.y;
                        }
                        _21305 = _21304;
                    }
                    else
                    {
                        float _21303;
                        if (_16767.x < 0.0)
                        {
                            _21303 = _14066.w;
                        }
                        else
                        {
                            _21303 = _14066.z;
                        }
                        _21305 = _21303;
                    }
                    float2 _16805 = fast::max((abs(_16767) - _16761) + float2(_21305), float2(0.0));
                    _21306 = dot(_16805, _16805) <= (_21305 * _21305);
                    break;
                } while(false);
                _21313 = !_21306;
                break;
            } while(false);
            if (_21313)
            {
                _21674 = _21222 + 0.25;
            }
            else
            {
                _21674 = _21222;
            }
        }
        if (_21222 == 0.0)
        {
            discard_fragment();
        }
        int _1730 = in.m_474 + 2;
        int2 _16840 = int2(_84.get_width(), _84.get_height());
        int _16841 = _16840.x;
        uint4 _16855 = uint4((_84.read(uint2(int2(spvSMod(_1730, _16841), _1730 / _16841)), 0) * 255.0) + float4(0.5));
        int _1733 = int(((_16855.x | (_16855.y << 8u)) | (_16855.z << 16u)) | (_16855.w << 24u));
        float4 _21234;
        do
        {
            int2 _17057 = int2(_84.get_width(), _84.get_height());
            int _17058 = _17057.x;
            uint4 _17072 = uint4((_84.read(uint2(int2(spvSMod(_1733, _17058), _1733 / _17058)), 0) * 255.0) + float4(0.5));
            int _16887 = int(((_17072.x | (_17072.y << 8u)) | (_17072.z << 16u)) | (_17072.w << 24u));
            if (_16887 == 0)
            {
                int _16892 = _1733 + 1;
                int2 _17086 = int2(_84.get_width(), _84.get_height());
                int _17087 = _17086.x;
                _21234 = float4(uint4((_84.read(uint2(int2(spvSMod(_16892, _17087), _16892 / _17087)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _16897 = _1733 + 1;
            int2 _17143 = int2(_84.get_width(), _84.get_height());
            int _17144 = _17143.x;
            uint4 _17158 = uint4((_84.read(uint2(int2(spvSMod(_16897, _17144), _16897 / _17144)), 0) * 255.0) + float4(0.5));
            int _17109 = _1733 + 2;
            int2 _17190 = int2(_84.get_width(), _84.get_height());
            int _17191 = _17190.x;
            uint4 _17205 = uint4((_84.read(uint2(int2(spvSMod(_17109, _17191), _17109 / _17191)), 0) * 255.0) + float4(0.5));
            float2 _16899 = in.m_303 - float2(as_type<float>(((_17158.x | (_17158.y << 8u)) | (_17158.z << 16u)) | (_17158.w << 24u)), as_type<float>(((_17205.x | (_17205.y << 8u)) | (_17205.z << 16u)) | (_17205.w << 24u)));
            int _16901 = _1733 + 3;
            int2 _17247 = int2(_84.get_width(), _84.get_height());
            int _17248 = _17247.x;
            uint4 _17262 = uint4((_84.read(uint2(int2(spvSMod(_16901, _17248), _16901 / _17248)), 0) * 255.0) + float4(0.5));
            float _17221 = as_type<float>(((_17262.x | (_17262.y << 8u)) | (_17262.z << 16u)) | (_17262.w << 24u));
            int _17213 = _1733 + 4;
            int2 _17294 = int2(_84.get_width(), _84.get_height());
            int _17295 = _17294.x;
            uint4 _17309 = uint4((_84.read(uint2(int2(spvSMod(_17213, _17295), _17213 / _17295)), 0) * 255.0) + float4(0.5));
            float _21223;
            if (_16887 == 1)
            {
                _21223 = dot(_16899, float2(_17221, as_type<float>(((_17309.x | (_17309.y << 8u)) | (_17309.z << 16u)) | (_17309.w << 24u))));
            }
            else
            {
                float _21224;
                if (_16887 == 2)
                {
                    _21224 = length(_16899) * _17221;
                }
                else
                {
                    _21224 = fract(((precise::atan2(_16899.y, _16899.x) * 0.15915493667125701904296875) + 0.5) - _17221);
                }
                _21223 = _21224;
            }
            int _16933 = _1733 + 5;
            int2 _17335 = int2(_84.get_width(), _84.get_height());
            int _17336 = _17335.x;
            uint4 _17350 = uint4((_84.read(uint2(int2(spvSMod(_16933, _17336), _16933 / _17336)), 0) * 255.0) + float4(0.5));
            int _16935 = int(((_17350.x | (_17350.y << 8u)) | (_17350.z << 16u)) | (_17350.w << 24u));
            float _21225;
            if (_16935 == 1)
            {
                _21225 = fract(_21223);
            }
            else
            {
                _21225 = _21223;
            }
            float _21226;
            if (_16935 == 2)
            {
                _21226 = 1.0 - abs(mod(_21225, 2.0) - 1.0);
            }
            else
            {
                _21226 = _21225;
            }
            int _16952 = _1733 + 6;
            int2 _17376 = int2(_84.get_width(), _84.get_height());
            int _17377 = _17376.x;
            uint4 _17391 = uint4((_84.read(uint2(int2(spvSMod(_16952, _17377), _16952 / _17377)), 0) * 255.0) + float4(0.5));
            int _16954 = int(((_17391.x | (_17391.y << 8u)) | (_17391.z << 16u)) | (_17391.w << 24u));
            int _16956 = _1733 + 7;
            if (_16954 == 0)
            {
                _21234 = float4(0.0);
                break;
            }
            if ((_16954 == 1) || (_21226 <= 0.0))
            {
                int _16968 = _1733 + 8;
                int2 _17405 = int2(_84.get_width(), _84.get_height());
                int _17406 = _17405.x;
                _21234 = float4(uint4((_84.read(uint2(int2(spvSMod(_16968, _17406), _16968 / _17406)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_21226 >= 1.0)
            {
                int _16978 = (_16956 + (2 * _16954)) - 1;
                int2 _17434 = int2(_84.get_width(), _84.get_height());
                int _17435 = _17434.x;
                _21234 = float4(uint4((_84.read(uint2(int2(spvSMod(_16978, _17435), _16978 / _17435)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _21229;
            _21229 = _16956;
            int _21227 = 1;
            for (;;)
            {
                bool _16986 = _21227 < (_16954 - 1);
                bool _16994;
                if (_16986)
                {
                    int _16990 = _21229 + 2;
                    int2 _17481 = int2(_84.get_width(), _84.get_height());
                    int _17482 = _17481.x;
                    uint4 _17496 = uint4((_84.read(uint2(int2(spvSMod(_16990, _17482), _16990 / _17482)), 0) * 255.0) + float4(0.5));
                    _16994 = _21226 > as_type<float>(((_17496.x | (_17496.y << 8u)) | (_17496.z << 16u)) | (_17496.w << 24u));
                }
                else
                {
                    _16994 = _16986;
                }
                if (_16994)
                {
                    _21229 += 2;
                    _21227++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _17528 = int2(_84.get_width(), _84.get_height());
            int _17529 = _17528.x;
            uint4 _17543 = uint4((_84.read(uint2(int2(spvSMod(_21229, _17529), _21229 / _17529)), 0) * 255.0) + float4(0.5));
            float _17502 = as_type<float>(((_17543.x | (_17543.y << 8u)) | (_17543.z << 16u)) | (_17543.w << 24u));
            int _17005 = _21229 + 2;
            int2 _17575 = int2(_84.get_width(), _84.get_height());
            int _17576 = _17575.x;
            uint4 _17590 = uint4((_84.read(uint2(int2(spvSMod(_17005, _17576), _17005 / _17576)), 0) * 255.0) + float4(0.5));
            float _17549 = as_type<float>(((_17590.x | (_17590.y << 8u)) | (_17590.z << 16u)) | (_17590.w << 24u));
            int _17008 = _21229 + 1;
            int2 _17604 = int2(_84.get_width(), _84.get_height());
            int _17605 = _17604.x;
            int _17011 = _21229 + 3;
            int2 _17633 = int2(_84.get_width(), _84.get_height());
            int _17634 = _17633.x;
            float _21232;
            if (_17549 > _17502)
            {
                _21232 = fast::clamp((_21226 - _17502) / (_17549 - _17502), 0.0, 1.0);
            }
            else
            {
                _21232 = 0.0;
            }
            _21234 = mix(float4(uint4((_84.read(uint2(int2(spvSMod(_17008, _17605), _17008 / _17605)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_84.read(uint2(int2(spvSMod(_17011, _17634), _17011 / _17634)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21232));
            break;
        } while(false);
        float4 _21254;
        if (_1519)
        {
            int2 _17704 = int2(_84.get_width(), _84.get_height());
            int _17705 = _17704.x;
            uint4 _17719 = uint4((_84.read(uint2(int2(spvSMod(_1287, _17705), _1287 / _17705)), 0) * 255.0) + float4(0.5));
            int _17670 = in.m_474 + 11;
            int2 _17751 = int2(_84.get_width(), _84.get_height());
            int _17752 = _17751.x;
            uint4 _17766 = uint4((_84.read(uint2(int2(spvSMod(_17670, _17752), _17670 / _17752)), 0) * 255.0) + float4(0.5));
            int _17656 = in.m_474 + 12;
            int2 _17808 = int2(_84.get_width(), _84.get_height());
            int _17809 = _17808.x;
            uint4 _17823 = uint4((_84.read(uint2(int2(spvSMod(_17656, _17809), _17656 / _17809)), 0) * 255.0) + float4(0.5));
            int _17774 = in.m_474 + 13;
            int2 _17855 = int2(_84.get_width(), _84.get_height());
            int _17856 = _17855.x;
            uint4 _17870 = uint4((_84.read(uint2(int2(spvSMod(_17774, _17856), _17774 / _17856)), 0) * 255.0) + float4(0.5));
            float4 _17662 = float4(as_type<float>(((_17719.x | (_17719.y << 8u)) | (_17719.z << 16u)) | (_17719.w << 24u)), as_type<float>(((_17766.x | (_17766.y << 8u)) | (_17766.z << 16u)) | (_17766.w << 24u)), as_type<float>(((_17823.x | (_17823.y << 8u)) | (_17823.z << 16u)) | (_17823.w << 24u)), as_type<float>(((_17870.x | (_17870.y << 8u)) | (_17870.z << 16u)) | (_17870.w << 24u)));
            int _1752 = in.m_474 + 14;
            int2 _17926 = int2(_84.get_width(), _84.get_height());
            int _17927 = _17926.x;
            uint4 _17941 = uint4((_84.read(uint2(int2(spvSMod(_1752, _17927), _1752 / _17927)), 0) * 255.0) + float4(0.5));
            int _17892 = in.m_474 + 15;
            int2 _17973 = int2(_84.get_width(), _84.get_height());
            int _17974 = _17973.x;
            uint4 _17988 = uint4((_84.read(uint2(int2(spvSMod(_17892, _17974), _17892 / _17974)), 0) * 255.0) + float4(0.5));
            int _17878 = in.m_474 + 16;
            int2 _18030 = int2(_84.get_width(), _84.get_height());
            int _18031 = _18030.x;
            uint4 _18045 = uint4((_84.read(uint2(int2(spvSMod(_17878, _18031), _17878 / _18031)), 0) * 255.0) + float4(0.5));
            int _17996 = in.m_474 + 17;
            int2 _18077 = int2(_84.get_width(), _84.get_height());
            int _18078 = _18077.x;
            uint4 _18092 = uint4((_84.read(uint2(int2(spvSMod(_17996, _18078), _17996 / _18078)), 0) * 255.0) + float4(0.5));
            float4 _17884 = float4(as_type<float>(((_17941.x | (_17941.y << 8u)) | (_17941.z << 16u)) | (_17941.w << 24u)), as_type<float>(((_17988.x | (_17988.y << 8u)) | (_17988.z << 16u)) | (_17988.w << 24u)), as_type<float>(((_18045.x | (_18045.y << 8u)) | (_18045.z << 16u)) | (_18045.w << 24u)), as_type<float>(((_18092.x | (_18092.y << 8u)) | (_18092.z << 16u)) | (_18092.w << 24u)));
            int _1757 = in.m_474 + 4;
            int2 _18155 = int2(_84.get_width(), _84.get_height());
            int _18156 = _18155.x;
            uint4 _18170 = uint4((_84.read(uint2(int2(spvSMod(_1757, _18156), _1757 / _18156)), 0) * 255.0) + float4(0.5));
            int _18121 = in.m_474 + 5;
            int2 _18202 = int2(_84.get_width(), _84.get_height());
            int _18203 = _18202.x;
            uint4 _18217 = uint4((_84.read(uint2(int2(spvSMod(_18121, _18203), _18121 / _18203)), 0) * 255.0) + float4(0.5));
            int _18104 = in.m_474 + 6;
            int2 _18259 = int2(_84.get_width(), _84.get_height());
            int _18260 = _18259.x;
            uint4 _18274 = uint4((_84.read(uint2(int2(spvSMod(_18104, _18260), _18104 / _18260)), 0) * 255.0) + float4(0.5));
            int _18225 = in.m_474 + 7;
            int2 _18306 = int2(_84.get_width(), _84.get_height());
            int _18307 = _18306.x;
            uint4 _18321 = uint4((_84.read(uint2(int2(spvSMod(_18225, _18307), _18225 / _18307)), 0) * 255.0) + float4(0.5));
            int _18111 = in.m_474 + 8;
            int2 _18363 = int2(_84.get_width(), _84.get_height());
            int _18364 = _18363.x;
            uint4 _18378 = uint4((_84.read(uint2(int2(spvSMod(_18111, _18364), _18111 / _18364)), 0) * 255.0) + float4(0.5));
            int _18329 = in.m_474 + 9;
            int2 _18410 = int2(_84.get_width(), _84.get_height());
            int _18411 = _18410.x;
            uint4 _18425 = uint4((_84.read(uint2(int2(spvSMod(_18329, _18411), _18329 / _18411)), 0) * 255.0) + float4(0.5));
            float2 _1766 = (((float2(as_type<float>(((_18170.x | (_18170.y << 8u)) | (_18170.z << 16u)) | (_18170.w << 24u)), as_type<float>(((_18217.x | (_18217.y << 8u)) | (_18217.z << 16u)) | (_18217.w << 24u))) * in.m_303.x) + (float2(as_type<float>(((_18274.x | (_18274.y << 8u)) | (_18274.z << 16u)) | (_18274.w << 24u)), as_type<float>(((_18321.x | (_18321.y << 8u)) | (_18321.z << 16u)) | (_18321.w << 24u))) * in.m_303.y)) + float2(as_type<float>(((_18378.x | (_18378.y << 8u)) | (_18378.z << 16u)) | (_18378.w << 24u)), as_type<float>(((_18425.x | (_18425.y << 8u)) | (_18425.z << 16u)) | (_18425.w << 24u)))) - _17662.xy;
            float2 _1771 = _17662.zw - _17662.xy;
            float4 _21237;
            if (_1518)
            {
                float4 _21236;
                do
                {
                    float2 _18472 = fast::max(_1771, float2(9.9999997473787516355514526367188e-05));
                    int _18480 = in.m_474 + 39;
                    int2 _18713 = int2(_84.get_width(), _84.get_height());
                    int _18714 = _18713.x;
                    uint4 _18728 = uint4((_84.read(uint2(int2(spvSMod(_18480, _18714), _18480 / _18714)), 0) * 255.0) + float4(0.5));
                    int _18679 = in.m_474 + 40;
                    int2 _18760 = int2(_84.get_width(), _84.get_height());
                    int _18761 = _18760.x;
                    uint4 _18775 = uint4((_84.read(uint2(int2(spvSMod(_18679, _18761), _18679 / _18761)), 0) * 255.0) + float4(0.5));
                    float2 _18487 = (_1766 / _18472) - (float2(as_type<float>(((_18728.x | (_18728.y << 8u)) | (_18728.z << 16u)) | (_18728.w << 24u)), as_type<float>(((_18775.x | (_18775.y << 8u)) | (_18775.z << 16u)) | (_18775.w << 24u))) / fast::max(_18472, float2(1.0)));
                    bool _18490 = any(_18487 < float2(0.0));
                    bool _18497;
                    if (!_18490)
                    {
                        _18497 = any(_18487 > float2(1.0));
                    }
                    else
                    {
                        _18497 = _18490;
                    }
                    if (_18497)
                    {
                        _21236 = float4(0.0);
                        break;
                    }
                    float4 _18507 = _973.sample(_973Smplr, mix(_17884.xy, _17884.zw, _18487));
                    int _18509 = in.m_474 + 18;
                    int2 _18801 = int2(_84.get_width(), _84.get_height());
                    int _18802 = _18801.x;
                    uint4 _18816 = uint4((_84.read(uint2(int2(spvSMod(_18509, _18802), _18509 / _18802)), 0) * 255.0) + float4(0.5));
                    if (int(((_18816.x | (_18816.y << 8u)) | (_18816.z << 16u)) | (_18816.w << 24u)) == 0)
                    {
                        _21236 = _18507;
                        break;
                    }
                    float _18517 = _18507.w;
                    float3 _21235;
                    if (_18517 > 9.9999997473787516355514526367188e-05)
                    {
                        _21235 = _18507.xyz / float3(_18517);
                    }
                    else
                    {
                        _21235 = float3(0.0);
                    }
                    int _18530 = in.m_474 + 19;
                    int2 _18848 = int2(_84.get_width(), _84.get_height());
                    int _18849 = _18848.x;
                    uint4 _18863 = uint4((_84.read(uint2(int2(spvSMod(_18530, _18849), _18530 / _18849)), 0) * 255.0) + float4(0.5));
                    int _18538 = in.m_474 + 20;
                    int2 _18895 = int2(_84.get_width(), _84.get_height());
                    int _18896 = _18895.x;
                    uint4 _18910 = uint4((_84.read(uint2(int2(spvSMod(_18538, _18896), _18538 / _18896)), 0) * 255.0) + float4(0.5));
                    int _18545 = in.m_474 + 21;
                    int2 _18942 = int2(_84.get_width(), _84.get_height());
                    int _18943 = _18942.x;
                    uint4 _18957 = uint4((_84.read(uint2(int2(spvSMod(_18545, _18943), _18545 / _18943)), 0) * 255.0) + float4(0.5));
                    int _18552 = in.m_474 + 22;
                    int2 _18989 = int2(_84.get_width(), _84.get_height());
                    int _18990 = _18989.x;
                    uint4 _19004 = uint4((_84.read(uint2(int2(spvSMod(_18552, _18990), _18552 / _18990)), 0) * 255.0) + float4(0.5));
                    int _18558 = in.m_474 + 23;
                    int2 _19036 = int2(_84.get_width(), _84.get_height());
                    int _19037 = _19036.x;
                    uint4 _19051 = uint4((_84.read(uint2(int2(spvSMod(_18558, _19037), _18558 / _19037)), 0) * 255.0) + float4(0.5));
                    int _18562 = in.m_474 + 24;
                    int2 _19083 = int2(_84.get_width(), _84.get_height());
                    int _19084 = _19083.x;
                    uint4 _19098 = uint4((_84.read(uint2(int2(spvSMod(_18562, _19084), _18562 / _19084)), 0) * 255.0) + float4(0.5));
                    int _18568 = in.m_474 + 25;
                    int2 _19130 = int2(_84.get_width(), _84.get_height());
                    int _19131 = _19130.x;
                    uint4 _19145 = uint4((_84.read(uint2(int2(spvSMod(_18568, _19131), _18568 / _19131)), 0) * 255.0) + float4(0.5));
                    int _18575 = in.m_474 + 26;
                    int2 _19177 = int2(_84.get_width(), _84.get_height());
                    int _19178 = _19177.x;
                    uint4 _19192 = uint4((_84.read(uint2(int2(spvSMod(_18575, _19178), _18575 / _19178)), 0) * 255.0) + float4(0.5));
                    int _18582 = in.m_474 + 27;
                    int2 _19224 = int2(_84.get_width(), _84.get_height());
                    int _19225 = _19224.x;
                    uint4 _19239 = uint4((_84.read(uint2(int2(spvSMod(_18582, _19225), _18582 / _19225)), 0) * 255.0) + float4(0.5));
                    int _18588 = in.m_474 + 28;
                    int2 _19271 = int2(_84.get_width(), _84.get_height());
                    int _19272 = _19271.x;
                    uint4 _19286 = uint4((_84.read(uint2(int2(spvSMod(_18588, _19272), _18588 / _19272)), 0) * 255.0) + float4(0.5));
                    int _18592 = in.m_474 + 29;
                    int2 _19318 = int2(_84.get_width(), _84.get_height());
                    int _19319 = _19318.x;
                    uint4 _19333 = uint4((_84.read(uint2(int2(spvSMod(_18592, _19319), _18592 / _19319)), 0) * 255.0) + float4(0.5));
                    int _18598 = in.m_474 + 30;
                    int2 _19365 = int2(_84.get_width(), _84.get_height());
                    int _19366 = _19365.x;
                    uint4 _19380 = uint4((_84.read(uint2(int2(spvSMod(_18598, _19366), _18598 / _19366)), 0) * 255.0) + float4(0.5));
                    int _18605 = in.m_474 + 31;
                    int2 _19412 = int2(_84.get_width(), _84.get_height());
                    int _19413 = _19412.x;
                    uint4 _19427 = uint4((_84.read(uint2(int2(spvSMod(_18605, _19413), _18605 / _19413)), 0) * 255.0) + float4(0.5));
                    int _18612 = in.m_474 + 32;
                    int2 _19459 = int2(_84.get_width(), _84.get_height());
                    int _19460 = _19459.x;
                    uint4 _19474 = uint4((_84.read(uint2(int2(spvSMod(_18612, _19460), _18612 / _19460)), 0) * 255.0) + float4(0.5));
                    int _18618 = in.m_474 + 33;
                    int2 _19506 = int2(_84.get_width(), _84.get_height());
                    int _19507 = _19506.x;
                    uint4 _19521 = uint4((_84.read(uint2(int2(spvSMod(_18618, _19507), _18618 / _19507)), 0) * 255.0) + float4(0.5));
                    int _18622 = in.m_474 + 34;
                    int2 _19553 = int2(_84.get_width(), _84.get_height());
                    int _19554 = _19553.x;
                    uint4 _19568 = uint4((_84.read(uint2(int2(spvSMod(_18622, _19554), _18622 / _19554)), 0) * 255.0) + float4(0.5));
                    int _18628 = in.m_474 + 35;
                    int2 _19600 = int2(_84.get_width(), _84.get_height());
                    int _19601 = _19600.x;
                    uint4 _19615 = uint4((_84.read(uint2(int2(spvSMod(_18628, _19601), _18628 / _19601)), 0) * 255.0) + float4(0.5));
                    int _18635 = in.m_474 + 36;
                    int2 _19647 = int2(_84.get_width(), _84.get_height());
                    int _19648 = _19647.x;
                    uint4 _19662 = uint4((_84.read(uint2(int2(spvSMod(_18635, _19648), _18635 / _19648)), 0) * 255.0) + float4(0.5));
                    int _18642 = in.m_474 + 37;
                    int2 _19694 = int2(_84.get_width(), _84.get_height());
                    int _19695 = _19694.x;
                    uint4 _19709 = uint4((_84.read(uint2(int2(spvSMod(_18642, _19695), _18642 / _19695)), 0) * 255.0) + float4(0.5));
                    int _18648 = in.m_474 + 38;
                    int2 _19741 = int2(_84.get_width(), _84.get_height());
                    int _19742 = _19741.x;
                    uint4 _19756 = uint4((_84.read(uint2(int2(spvSMod(_18648, _19742), _18648 / _19742)), 0) * 255.0) + float4(0.5));
                    float4 _18655 = float4(((((as_type<float>(((_18863.x | (_18863.y << 8u)) | (_18863.z << 16u)) | (_18863.w << 24u)) * _21235.x) + (as_type<float>(((_18910.x | (_18910.y << 8u)) | (_18910.z << 16u)) | (_18910.w << 24u)) * _21235.y)) + (as_type<float>(((_18957.x | (_18957.y << 8u)) | (_18957.z << 16u)) | (_18957.w << 24u)) * _21235.z)) + (as_type<float>(((_19004.x | (_19004.y << 8u)) | (_19004.z << 16u)) | (_19004.w << 24u)) * _18517)) + as_type<float>(((_19051.x | (_19051.y << 8u)) | (_19051.z << 16u)) | (_19051.w << 24u)), ((((as_type<float>(((_19098.x | (_19098.y << 8u)) | (_19098.z << 16u)) | (_19098.w << 24u)) * _21235.x) + (as_type<float>(((_19145.x | (_19145.y << 8u)) | (_19145.z << 16u)) | (_19145.w << 24u)) * _21235.y)) + (as_type<float>(((_19192.x | (_19192.y << 8u)) | (_19192.z << 16u)) | (_19192.w << 24u)) * _21235.z)) + (as_type<float>(((_19239.x | (_19239.y << 8u)) | (_19239.z << 16u)) | (_19239.w << 24u)) * _18517)) + as_type<float>(((_19286.x | (_19286.y << 8u)) | (_19286.z << 16u)) | (_19286.w << 24u)), ((((as_type<float>(((_19333.x | (_19333.y << 8u)) | (_19333.z << 16u)) | (_19333.w << 24u)) * _21235.x) + (as_type<float>(((_19380.x | (_19380.y << 8u)) | (_19380.z << 16u)) | (_19380.w << 24u)) * _21235.y)) + (as_type<float>(((_19427.x | (_19427.y << 8u)) | (_19427.z << 16u)) | (_19427.w << 24u)) * _21235.z)) + (as_type<float>(((_19474.x | (_19474.y << 8u)) | (_19474.z << 16u)) | (_19474.w << 24u)) * _18517)) + as_type<float>(((_19521.x | (_19521.y << 8u)) | (_19521.z << 16u)) | (_19521.w << 24u)), ((((as_type<float>(((_19568.x | (_19568.y << 8u)) | (_19568.z << 16u)) | (_19568.w << 24u)) * _21235.x) + (as_type<float>(((_19615.x | (_19615.y << 8u)) | (_19615.z << 16u)) | (_19615.w << 24u)) * _21235.y)) + (as_type<float>(((_19662.x | (_19662.y << 8u)) | (_19662.z << 16u)) | (_19662.w << 24u)) * _21235.z)) + (as_type<float>(((_19709.x | (_19709.y << 8u)) | (_19709.z << 16u)) | (_19709.w << 24u)) * _18517)) + as_type<float>(((_19756.x | (_19756.y << 8u)) | (_19756.z << 16u)) | (_19756.w << 24u)));
                    float4 _18658 = fast::clamp(_18655, float4(0.0), float4(1.0));
                    float _18662 = _18658.w;
                    _21236 = float4(_18658.xyz * _18662, _18662);
                    break;
                } while(false);
                _21237 = _21236;
            }
            else
            {
                _21237 = _973.sample(_973Smplr, mix(_17884.xy, _17884.zw, _1766 / _1771));
            }
            float4 _21255;
            if (_1513)
            {
                _21255 = _21234 * _21237;
            }
            else
            {
                if (!_1515)
                {
                    int _1819 = in.m_474 + 3;
                    int2 _19788 = int2(_84.get_width(), _84.get_height());
                    int _19789 = _19788.x;
                    uint4 _19803 = uint4((_84.read(uint2(int2(spvSMod(_1819, _19789), _1819 / _19789)), 0) * 255.0) + float4(0.5));
                    float _1823 = as_type<float>(((_19803.x | (_19803.y << 8u)) | (_19803.z << 16u)) | (_19803.w << 24u)) * _21222;
                    out.m_1281 = float4((_21234.xyz * _21237.xyz) * _1823, (_21234.w * _21237.w) * _1823);
                    break;
                }
                float4 _21209 = _21234;
                _21209.w = _21234.w * _21237.w;
                _21255 = _21209;
            }
            _21254 = _21255;
        }
        else
        {
            _21254 = _21234;
        }
        int _1848 = in.m_474 + 3;
        int2 _19835 = int2(_84.get_width(), _84.get_height());
        int _19836 = _19835.x;
        uint4 _19850 = uint4((_84.read(uint2(int2(spvSMod(_1848, _19836), _1848 / _19836)), 0) * 255.0) + float4(0.5));
        out.m_1281 = float4(_21254.xyz, (_21254.w * as_type<float>(((_19850.x | (_19850.y << 8u)) | (_19850.z << 16u)) | (_19850.w << 24u))) * _21222);
        break;
    } while(false);
    return out;
}

