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

constant bool _21314 = {};

struct main0_out
{
    float4 m_1291 [[color(0)]];
};

struct main0_in
{
    float2 m_308 [[user(locn0)]];
    int m_479 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _89 [[texture(0)]], texture2d<float> _978 [[texture(1)]], sampler _89Smplr [[sampler(0)]], sampler _978Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1932 = int2(_89.get_width(), _89.get_height());
        int _1933 = _1932.x;
        uint4 _1947 = uint4((_89.read(uint2(int2(spvSMod(in.m_479, _1933), in.m_479 / _1933)), 0) * 255.0) + float4(0.5));
        int _1202 = int(((_1947.x | (_1947.y << 8u)) | (_1947.z << 16u)) | (_1947.w << 24u));
        bool _1204 = _1202 == 0;
        bool _1213;
        if (_1204)
        {
            int _1208 = in.m_479 + 1;
            int2 _1973 = int2(_89.get_width(), _89.get_height());
            int _1974 = _1973.x;
            uint4 _1988 = uint4((_89.read(uint2(int2(spvSMod(_1208, _1974), _1208 / _1974)), 0) * 255.0) + float4(0.5));
            _1213 = int(((_1988.x | (_1988.y << 8u)) | (_1988.z << 16u)) | (_1988.w << 24u)) == 0;
        }
        else
        {
            _1213 = _1204;
        }
        if (_1213)
        {
            int _1218 = in.m_479 + 2;
            int2 _2014 = int2(_89.get_width(), _89.get_height());
            int _2015 = _2014.x;
            uint4 _2029 = uint4((_89.read(uint2(int2(spvSMod(_1218, _2015), _1218 / _2015)), 0) * 255.0) + float4(0.5));
            int _1221 = int(((_2029.x | (_2029.y << 8u)) | (_2029.z << 16u)) | (_2029.w << 24u));
            int2 _2055 = int2(_89.get_width(), _89.get_height());
            int _2056 = _2055.x;
            uint4 _2070 = uint4((_89.read(uint2(int2(spvSMod(_1221, _2056), _1221 / _2056)), 0) * 255.0) + float4(0.5));
            if (int(((_2070.x | (_2070.y << 8u)) | (_2070.z << 16u)) | (_2070.w << 24u)) == 0)
            {
                int _1231 = in.m_479 + 10;
                int2 _2126 = int2(_89.get_width(), _89.get_height());
                int _2127 = _2126.x;
                uint4 _2141 = uint4((_89.read(uint2(int2(spvSMod(_1231, _2127), _1231 / _2127)), 0) * 255.0) + float4(0.5));
                int _2092 = in.m_479 + 11;
                int2 _2173 = int2(_89.get_width(), _89.get_height());
                int _2174 = _2173.x;
                uint4 _2188 = uint4((_89.read(uint2(int2(spvSMod(_2092, _2174), _2092 / _2174)), 0) * 255.0) + float4(0.5));
                int _2078 = in.m_479 + 12;
                int2 _2230 = int2(_89.get_width(), _89.get_height());
                int _2231 = _2230.x;
                uint4 _2245 = uint4((_89.read(uint2(int2(spvSMod(_2078, _2231), _2078 / _2231)), 0) * 255.0) + float4(0.5));
                int _2196 = in.m_479 + 13;
                int2 _2277 = int2(_89.get_width(), _89.get_height());
                int _2278 = _2277.x;
                uint4 _2292 = uint4((_89.read(uint2(int2(spvSMod(_2196, _2278), _2196 / _2278)), 0) * 255.0) + float4(0.5));
                float4 _2084 = float4(as_type<float>(((_2141.x | (_2141.y << 8u)) | (_2141.z << 16u)) | (_2141.w << 24u)), as_type<float>(((_2188.x | (_2188.y << 8u)) | (_2188.z << 16u)) | (_2188.w << 24u)), as_type<float>(((_2245.x | (_2245.y << 8u)) | (_2245.z << 16u)) | (_2245.w << 24u)), as_type<float>(((_2292.x | (_2292.y << 8u)) | (_2292.z << 16u)) | (_2292.w << 24u)));
                int _1236 = in.m_479 + 4;
                int2 _2355 = int2(_89.get_width(), _89.get_height());
                int _2356 = _2355.x;
                uint4 _2370 = uint4((_89.read(uint2(int2(spvSMod(_1236, _2356), _1236 / _2356)), 0) * 255.0) + float4(0.5));
                int _2321 = in.m_479 + 5;
                int2 _2402 = int2(_89.get_width(), _89.get_height());
                int _2403 = _2402.x;
                uint4 _2417 = uint4((_89.read(uint2(int2(spvSMod(_2321, _2403), _2321 / _2403)), 0) * 255.0) + float4(0.5));
                int _2304 = in.m_479 + 6;
                int2 _2459 = int2(_89.get_width(), _89.get_height());
                int _2460 = _2459.x;
                uint4 _2474 = uint4((_89.read(uint2(int2(spvSMod(_2304, _2460), _2304 / _2460)), 0) * 255.0) + float4(0.5));
                int _2425 = in.m_479 + 7;
                int2 _2506 = int2(_89.get_width(), _89.get_height());
                int _2507 = _2506.x;
                uint4 _2521 = uint4((_89.read(uint2(int2(spvSMod(_2425, _2507), _2425 / _2507)), 0) * 255.0) + float4(0.5));
                int _2311 = in.m_479 + 8;
                int2 _2563 = int2(_89.get_width(), _89.get_height());
                int _2564 = _2563.x;
                uint4 _2578 = uint4((_89.read(uint2(int2(spvSMod(_2311, _2564), _2311 / _2564)), 0) * 255.0) + float4(0.5));
                int _2529 = in.m_479 + 9;
                int2 _2610 = int2(_89.get_width(), _89.get_height());
                int _2611 = _2610.x;
                uint4 _2625 = uint4((_89.read(uint2(int2(spvSMod(_2529, _2611), _2529 / _2611)), 0) * 255.0) + float4(0.5));
                float2 _2313 = ((float2(as_type<float>(((_2370.x | (_2370.y << 8u)) | (_2370.z << 16u)) | (_2370.w << 24u)), as_type<float>(((_2417.x | (_2417.y << 8u)) | (_2417.z << 16u)) | (_2417.w << 24u))) * in.m_308.x) + (float2(as_type<float>(((_2474.x | (_2474.y << 8u)) | (_2474.z << 16u)) | (_2474.w << 24u)), as_type<float>(((_2521.x | (_2521.y << 8u)) | (_2521.z << 16u)) | (_2521.w << 24u))) * in.m_308.y)) + float2(as_type<float>(((_2578.x | (_2578.y << 8u)) | (_2578.z << 16u)) | (_2578.w << 24u)), as_type<float>(((_2625.x | (_2625.y << 8u)) | (_2625.z << 16u)) | (_2625.w << 24u)));
                bool _1245 = all(_2313 >= _2084.xy);
                bool _1253;
                if (_1245)
                {
                    _1253 = all(_2313 < _2084.zw);
                }
                else
                {
                    _1253 = _1245;
                }
                if (_1253)
                {
                    int _1258 = _1221 + 1;
                    int2 _2639 = int2(_89.get_width(), _89.get_height());
                    int _2640 = _2639.x;
                    float4 _2633 = float4(uint4((_89.read(uint2(int2(spvSMod(_1258, _2640), _1258 / _2640)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _1275 = fast::clamp(fast::min(_2313 - _2084.xy, _2084.zw - _2313) + float2(0.5), float2(0.0), float2(1.0));
                    int _1277 = in.m_479 + 3;
                    int2 _2686 = int2(_89.get_width(), _89.get_height());
                    int _2687 = _2686.x;
                    uint4 _2701 = uint4((_89.read(uint2(int2(spvSMod(_1277, _2687), _1277 / _2687)), 0) * 255.0) + float4(0.5));
                    _2633.w = _2633.w * ((as_type<float>(((_2701.x | (_2701.y << 8u)) | (_2701.z << 16u)) | (_2701.w << 24u)) * _1275.x) * _1275.y);
                    out.m_1291 = _2633;
                    break;
                }
                discard_fragment();
            }
        }
        int _1297 = in.m_479 + 10;
        if (_1202 == 2)
        {
            int _1304 = in.m_479 + 4;
            int2 _2764 = int2(_89.get_width(), _89.get_height());
            int _2765 = _2764.x;
            uint4 _2779 = uint4((_89.read(uint2(int2(spvSMod(_1304, _2765), _1304 / _2765)), 0) * 255.0) + float4(0.5));
            int _2730 = in.m_479 + 5;
            int2 _2811 = int2(_89.get_width(), _89.get_height());
            int _2812 = _2811.x;
            uint4 _2826 = uint4((_89.read(uint2(int2(spvSMod(_2730, _2812), _2730 / _2812)), 0) * 255.0) + float4(0.5));
            int _2713 = in.m_479 + 6;
            int2 _2868 = int2(_89.get_width(), _89.get_height());
            int _2869 = _2868.x;
            uint4 _2883 = uint4((_89.read(uint2(int2(spvSMod(_2713, _2869), _2713 / _2869)), 0) * 255.0) + float4(0.5));
            int _2834 = in.m_479 + 7;
            int2 _2915 = int2(_89.get_width(), _89.get_height());
            int _2916 = _2915.x;
            uint4 _2930 = uint4((_89.read(uint2(int2(spvSMod(_2834, _2916), _2834 / _2916)), 0) * 255.0) + float4(0.5));
            int _2720 = in.m_479 + 8;
            int2 _2972 = int2(_89.get_width(), _89.get_height());
            int _2973 = _2972.x;
            uint4 _2987 = uint4((_89.read(uint2(int2(spvSMod(_2720, _2973), _2720 / _2973)), 0) * 255.0) + float4(0.5));
            int _2938 = in.m_479 + 9;
            int2 _3019 = int2(_89.get_width(), _89.get_height());
            int _3020 = _3019.x;
            uint4 _3034 = uint4((_89.read(uint2(int2(spvSMod(_2938, _3020), _2938 / _3020)), 0) * 255.0) + float4(0.5));
            float2 _2722 = ((float2(as_type<float>(((_2779.x | (_2779.y << 8u)) | (_2779.z << 16u)) | (_2779.w << 24u)), as_type<float>(((_2826.x | (_2826.y << 8u)) | (_2826.z << 16u)) | (_2826.w << 24u))) * in.m_308.x) + (float2(as_type<float>(((_2883.x | (_2883.y << 8u)) | (_2883.z << 16u)) | (_2883.w << 24u)), as_type<float>(((_2930.x | (_2930.y << 8u)) | (_2930.z << 16u)) | (_2930.w << 24u))) * in.m_308.y)) + float2(as_type<float>(((_2987.x | (_2987.y << 8u)) | (_2987.z << 16u)) | (_2987.w << 24u)), as_type<float>(((_3034.x | (_3034.y << 8u)) | (_3034.z << 16u)) | (_3034.w << 24u)));
            int2 _3090 = int2(_89.get_width(), _89.get_height());
            int _3091 = _3090.x;
            uint4 _3105 = uint4((_89.read(uint2(int2(spvSMod(_1297, _3091), _1297 / _3091)), 0) * 255.0) + float4(0.5));
            int _3056 = in.m_479 + 11;
            int2 _3137 = int2(_89.get_width(), _89.get_height());
            int _3138 = _3137.x;
            uint4 _3152 = uint4((_89.read(uint2(int2(spvSMod(_3056, _3138), _3056 / _3138)), 0) * 255.0) + float4(0.5));
            int _3042 = in.m_479 + 12;
            int2 _3194 = int2(_89.get_width(), _89.get_height());
            int _3195 = _3194.x;
            uint4 _3209 = uint4((_89.read(uint2(int2(spvSMod(_3042, _3195), _3042 / _3195)), 0) * 255.0) + float4(0.5));
            int _3160 = in.m_479 + 13;
            int2 _3241 = int2(_89.get_width(), _89.get_height());
            int _3242 = _3241.x;
            uint4 _3256 = uint4((_89.read(uint2(int2(spvSMod(_3160, _3242), _3160 / _3242)), 0) * 255.0) + float4(0.5));
            float4 _3048 = float4(as_type<float>(((_3105.x | (_3105.y << 8u)) | (_3105.z << 16u)) | (_3105.w << 24u)), as_type<float>(((_3152.x | (_3152.y << 8u)) | (_3152.z << 16u)) | (_3152.w << 24u)), as_type<float>(((_3209.x | (_3209.y << 8u)) | (_3209.z << 16u)) | (_3209.w << 24u)), as_type<float>(((_3256.x | (_3256.y << 8u)) | (_3256.z << 16u)) | (_3256.w << 24u)));
            int _1315 = in.m_479 + 14;
            int2 _3312 = int2(_89.get_width(), _89.get_height());
            int _3313 = _3312.x;
            uint4 _3327 = uint4((_89.read(uint2(int2(spvSMod(_1315, _3313), _1315 / _3313)), 0) * 255.0) + float4(0.5));
            float _3286 = as_type<float>(((_3327.x | (_3327.y << 8u)) | (_3327.z << 16u)) | (_3327.w << 24u));
            int _3278 = in.m_479 + 15;
            int2 _3359 = int2(_89.get_width(), _89.get_height());
            int _3360 = _3359.x;
            uint4 _3374 = uint4((_89.read(uint2(int2(spvSMod(_3278, _3360), _3278 / _3360)), 0) * 255.0) + float4(0.5));
            float _3333 = as_type<float>(((_3374.x | (_3374.y << 8u)) | (_3374.z << 16u)) | (_3374.w << 24u));
            int _3264 = in.m_479 + 16;
            int2 _3416 = int2(_89.get_width(), _89.get_height());
            int _3417 = _3416.x;
            uint4 _3431 = uint4((_89.read(uint2(int2(spvSMod(_3264, _3417), _3264 / _3417)), 0) * 255.0) + float4(0.5));
            float _3390 = as_type<float>(((_3431.x | (_3431.y << 8u)) | (_3431.z << 16u)) | (_3431.w << 24u));
            int _3382 = in.m_479 + 17;
            int2 _3463 = int2(_89.get_width(), _89.get_height());
            int _3464 = _3463.x;
            uint4 _3478 = uint4((_89.read(uint2(int2(spvSMod(_3382, _3464), _3382 / _3464)), 0) * 255.0) + float4(0.5));
            float _3437 = as_type<float>(((_3478.x | (_3478.y << 8u)) | (_3478.z << 16u)) | (_3478.w << 24u));
            int _1320 = in.m_479 + 18;
            int2 _3510 = int2(_89.get_width(), _89.get_height());
            int _3511 = _3510.x;
            uint4 _3525 = uint4((_89.read(uint2(int2(spvSMod(_1320, _3511), _1320 / _3511)), 0) * 255.0) + float4(0.5));
            float _1323 = fast::max(as_type<float>(((_3525.x | (_3525.y << 8u)) | (_3525.z << 16u)) | (_3525.w << 24u)), 0.0);
            float2 _3540 = (_3048.zw - _3048.xy) * 0.5;
            float2 _3546 = _2722 - (_3048.xy + _3540);
            float _21597;
            if (_3546.y < 0.0)
            {
                _21597 = (_3546.x < 0.0) ? _3286 : _3333;
            }
            else
            {
                _21597 = (_3546.x < 0.0) ? _3437 : _3390;
            }
            float2 _3582 = (abs(_3546) - _3540) + float2(_21597);
            float _3595 = (length(fast::max(_3582, float2(0.0))) + fast::min(fast::max(_3582.x, _3582.y), 0.0)) - _21597;
            float _1336 = -_1323;
            float4 _1340 = _3048 + float4(_1323, _1323, _1336, _1336);
            float4 _1346 = fast::max(float4(_3286, _3333, _3390, _3437) - float4(_1323), float4(0.0));
            float2 _3608 = _1340.xy;
            float2 _3610 = (_1340.zw - _3608) * 0.5;
            float2 _3616 = _2722 - (_3608 + _3610);
            float _21600;
            if (_3616.y < 0.0)
            {
                float _21599;
                if (_3616.x < 0.0)
                {
                    _21599 = _1346.x;
                }
                else
                {
                    _21599 = _1346.y;
                }
                _21600 = _21599;
            }
            else
            {
                float _21598;
                if (_3616.x < 0.0)
                {
                    _21598 = _1346.w;
                }
                else
                {
                    _21598 = _1346.z;
                }
                _21600 = _21598;
            }
            float2 _3652 = (abs(_3616) - _3610) + float2(_21600);
            float _1354 = fwidth(_3595);
            float _1355 = fast::max(_1354, 9.9999997473787516355514526367188e-05);
            float _21799 = (_1323 <= 0.0) ? 0.0 : (fast::clamp(0.5 - (_3595 / _1355), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_3652, float2(0.0))) + fast::min(fast::max(_3652.x, _3652.y), 0.0)) - _21600) / _1355), 0.0, 1.0)));
            if (_21799 <= 0.0)
            {
                discard_fragment();
            }
            float _21677;
            do
            {
                int _3677 = in.m_479 + 1;
                int2 _3738 = int2(_89.get_width(), _89.get_height());
                int _3739 = _3738.x;
                uint4 _3753 = uint4((_89.read(uint2(int2(spvSMod(_3677, _3739), _3677 / _3739)), 0) * 255.0) + float4(0.5));
                if (int(((_3753.x | (_3753.y << 8u)) | (_3753.z << 16u)) | (_3753.w << 24u)) == 0)
                {
                    _21677 = 1.0;
                    break;
                }
                float _21603;
                _21603 = 0.0;
                bool _21630;
                float _21754;
                bool _21633;
                for (int _21602 = 0; _21602 < 4; _21633 = _21630, _21603 = _21754, _21602++)
                {
                    float2 _3700 = in.m_308 + ((float2(float(_21602 & 1), float(_21602 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _3929 = int2(_89.get_width(), _89.get_height());
                        int _3930 = _3929.x;
                        uint4 _3944 = uint4((_89.read(uint2(int2(spvSMod(_3677, _3930), _3677 / _3930)), 0) * 255.0) + float4(0.5));
                        int _3782 = int(((_3944.x | (_3944.y << 8u)) | (_3944.z << 16u)) | (_3944.w << 24u));
                        bool _21620;
                        bool _21631;
                        int _21604 = _3782;
                        for (;;)
                        {
                            if (_21604 != 0)
                            {
                                int _3789 = _21604 + 2;
                                int2 _4007 = int2(_89.get_width(), _89.get_height());
                                int _4008 = _4007.x;
                                uint4 _4022 = uint4((_89.read(uint2(int2(spvSMod(_3789, _4008), _3789 / _4008)), 0) * 255.0) + float4(0.5));
                                int _3973 = _21604 + 3;
                                int2 _4054 = int2(_89.get_width(), _89.get_height());
                                int _4055 = _4054.x;
                                uint4 _4069 = uint4((_89.read(uint2(int2(spvSMod(_3973, _4055), _3973 / _4055)), 0) * 255.0) + float4(0.5));
                                int _3956 = _21604 + 4;
                                int2 _4111 = int2(_89.get_width(), _89.get_height());
                                int _4112 = _4111.x;
                                uint4 _4126 = uint4((_89.read(uint2(int2(spvSMod(_3956, _4112), _3956 / _4112)), 0) * 255.0) + float4(0.5));
                                int _4077 = _21604 + 5;
                                int2 _4158 = int2(_89.get_width(), _89.get_height());
                                int _4159 = _4158.x;
                                uint4 _4173 = uint4((_89.read(uint2(int2(spvSMod(_4077, _4159), _4077 / _4159)), 0) * 255.0) + float4(0.5));
                                int _3963 = _21604 + 6;
                                int2 _4215 = int2(_89.get_width(), _89.get_height());
                                int _4216 = _4215.x;
                                uint4 _4230 = uint4((_89.read(uint2(int2(spvSMod(_3963, _4216), _3963 / _4216)), 0) * 255.0) + float4(0.5));
                                int _4181 = _21604 + 7;
                                int2 _4262 = int2(_89.get_width(), _89.get_height());
                                int _4263 = _4262.x;
                                uint4 _4277 = uint4((_89.read(uint2(int2(spvSMod(_4181, _4263), _4181 / _4263)), 0) * 255.0) + float4(0.5));
                                float2 _3965 = ((float2(as_type<float>(((_4022.x | (_4022.y << 8u)) | (_4022.z << 16u)) | (_4022.w << 24u)), as_type<float>(((_4069.x | (_4069.y << 8u)) | (_4069.z << 16u)) | (_4069.w << 24u))) * _3700.x) + (float2(as_type<float>(((_4126.x | (_4126.y << 8u)) | (_4126.z << 16u)) | (_4126.w << 24u)), as_type<float>(((_4173.x | (_4173.y << 8u)) | (_4173.z << 16u)) | (_4173.w << 24u))) * _3700.y)) + float2(as_type<float>(((_4230.x | (_4230.y << 8u)) | (_4230.z << 16u)) | (_4230.w << 24u)), as_type<float>(((_4277.x | (_4277.y << 8u)) | (_4277.z << 16u)) | (_4277.w << 24u)));
                                int _3793 = _21604 + 1;
                                int2 _4303 = int2(_89.get_width(), _89.get_height());
                                int _4304 = _4303.x;
                                uint4 _4318 = uint4((_89.read(uint2(int2(spvSMod(_3793, _4304), _3793 / _4304)), 0) * 255.0) + float4(0.5));
                                if (int(((_4318.x | (_4318.y << 8u)) | (_4318.z << 16u)) | (_4318.w << 24u)) == 1)
                                {
                                    int _3799 = _21604 + 9;
                                    int2 _4344 = int2(_89.get_width(), _89.get_height());
                                    int _4345 = _4344.x;
                                    uint4 _4359 = uint4((_89.read(uint2(int2(spvSMod(_3799, _4345), _3799 / _4345)), 0) * 255.0) + float4(0.5));
                                    int _3801 = int(((_4359.x | (_4359.y << 8u)) | (_4359.z << 16u)) | (_4359.w << 24u));
                                    int _3803 = _21604 + 10;
                                    int _21611;
                                    _21611 = 0;
                                    int _21757;
                                    for (int _21609 = _3803; _21609 < (_3803 + (_3801 * 4)); _21611 = _21757, _21609 += 4)
                                    {
                                        int2 _4415 = int2(_89.get_width(), _89.get_height());
                                        int _4416 = _4415.x;
                                        uint4 _4430 = uint4((_89.read(uint2(int2(spvSMod(_21609, _4416), _21609 / _4416)), 0) * 255.0) + float4(0.5));
                                        float _4389 = as_type<float>(((_4430.x | (_4430.y << 8u)) | (_4430.z << 16u)) | (_4430.w << 24u));
                                        int _4381 = _21609 + 1;
                                        int2 _4462 = int2(_89.get_width(), _89.get_height());
                                        int _4463 = _4462.x;
                                        uint4 _4477 = uint4((_89.read(uint2(int2(spvSMod(_4381, _4463), _4381 / _4463)), 0) * 255.0) + float4(0.5));
                                        float _4436 = as_type<float>(((_4477.x | (_4477.y << 8u)) | (_4477.z << 16u)) | (_4477.w << 24u));
                                        int _4367 = _21609 + 2;
                                        int2 _4519 = int2(_89.get_width(), _89.get_height());
                                        int _4520 = _4519.x;
                                        uint4 _4534 = uint4((_89.read(uint2(int2(spvSMod(_4367, _4520), _4367 / _4520)), 0) * 255.0) + float4(0.5));
                                        int _4485 = _21609 + 3;
                                        int2 _4566 = int2(_89.get_width(), _89.get_height());
                                        int _4567 = _4566.x;
                                        uint4 _4581 = uint4((_89.read(uint2(int2(spvSMod(_4485, _4567), _4485 / _4567)), 0) * 255.0) + float4(0.5));
                                        float _4540 = as_type<float>(((_4581.x | (_4581.y << 8u)) | (_4581.z << 16u)) | (_4581.w << 24u));
                                        bool _3826 = (_4436 <= _3965.y) != (_4540 <= _3965.y);
                                        bool _3852;
                                        if (_3826)
                                        {
                                            _3852 = (_4389 + (((_3965.y - _4436) * (as_type<float>(((_4534.x | (_4534.y << 8u)) | (_4534.z << 16u)) | (_4534.w << 24u)) - _4389)) / (_4540 - _4436))) > _3965.x;
                                        }
                                        else
                                        {
                                            _3852 = _3826;
                                        }
                                        if (_3852)
                                        {
                                            _21757 = _21611 + ((_4540 > _4436) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _21757 = _21611;
                                        }
                                    }
                                    int _3868 = _21604 + 8;
                                    int2 _4607 = int2(_89.get_width(), _89.get_height());
                                    int _4608 = _4607.x;
                                    uint4 _4622 = uint4((_89.read(uint2(int2(spvSMod(_3868, _4608), _3868 / _4608)), 0) * 255.0) + float4(0.5));
                                    bool _21612;
                                    if ((((_4622.x | (_4622.y << 8u)) | (_4622.z << 16u)) | (_4622.w << 24u)) == 0u)
                                    {
                                        _21612 = _21611 == 0;
                                    }
                                    else
                                    {
                                        _21612 = (_21611 & 1) == 0;
                                    }
                                    if (_21612)
                                    {
                                        _21631 = false;
                                        _21620 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _3884 = _21604 + 8;
                                    int2 _4678 = int2(_89.get_width(), _89.get_height());
                                    int _4679 = _4678.x;
                                    uint4 _4693 = uint4((_89.read(uint2(int2(spvSMod(_3884, _4679), _3884 / _4679)), 0) * 255.0) + float4(0.5));
                                    int _4644 = _21604 + 9;
                                    int2 _4725 = int2(_89.get_width(), _89.get_height());
                                    int _4726 = _4725.x;
                                    uint4 _4740 = uint4((_89.read(uint2(int2(spvSMod(_4644, _4726), _4644 / _4726)), 0) * 255.0) + float4(0.5));
                                    int _4630 = _21604 + 10;
                                    int2 _4782 = int2(_89.get_width(), _89.get_height());
                                    int _4783 = _4782.x;
                                    uint4 _4797 = uint4((_89.read(uint2(int2(spvSMod(_4630, _4783), _4630 / _4783)), 0) * 255.0) + float4(0.5));
                                    int _4748 = _21604 + 11;
                                    int2 _4829 = int2(_89.get_width(), _89.get_height());
                                    int _4830 = _4829.x;
                                    uint4 _4844 = uint4((_89.read(uint2(int2(spvSMod(_4748, _4830), _4748 / _4830)), 0) * 255.0) + float4(0.5));
                                    float4 _4636 = float4(as_type<float>(((_4693.x | (_4693.y << 8u)) | (_4693.z << 16u)) | (_4693.w << 24u)), as_type<float>(((_4740.x | (_4740.y << 8u)) | (_4740.z << 16u)) | (_4740.w << 24u)), as_type<float>(((_4797.x | (_4797.y << 8u)) | (_4797.z << 16u)) | (_4797.w << 24u)), as_type<float>(((_4844.x | (_4844.y << 8u)) | (_4844.z << 16u)) | (_4844.w << 24u)));
                                    int _3887 = _21604 + 12;
                                    int2 _4900 = int2(_89.get_width(), _89.get_height());
                                    int _4901 = _4900.x;
                                    uint4 _4915 = uint4((_89.read(uint2(int2(spvSMod(_3887, _4901), _3887 / _4901)), 0) * 255.0) + float4(0.5));
                                    int _4866 = _21604 + 13;
                                    int2 _4947 = int2(_89.get_width(), _89.get_height());
                                    int _4948 = _4947.x;
                                    uint4 _4962 = uint4((_89.read(uint2(int2(spvSMod(_4866, _4948), _4866 / _4948)), 0) * 255.0) + float4(0.5));
                                    int _4852 = _21604 + 14;
                                    int2 _5004 = int2(_89.get_width(), _89.get_height());
                                    int _5005 = _5004.x;
                                    uint4 _5019 = uint4((_89.read(uint2(int2(spvSMod(_4852, _5005), _4852 / _5005)), 0) * 255.0) + float4(0.5));
                                    int _4970 = _21604 + 15;
                                    int2 _5051 = int2(_89.get_width(), _89.get_height());
                                    int _5052 = _5051.x;
                                    uint4 _5066 = uint4((_89.read(uint2(int2(spvSMod(_4970, _5052), _4970 / _5052)), 0) * 255.0) + float4(0.5));
                                    bool _21608;
                                    do
                                    {
                                        bool _5083 = any(_3965 < _4636.xy);
                                        bool _5092;
                                        if (!_5083)
                                        {
                                            _5092 = any(_3965 >= _4636.zw);
                                        }
                                        else
                                        {
                                            _5092 = _5083;
                                        }
                                        if (_5092)
                                        {
                                            _21608 = false;
                                            break;
                                        }
                                        float2 _5100 = (_4636.zw - _4636.xy) * 0.5;
                                        float2 _5106 = _3965 - (_4636.xy + _5100);
                                        float _21607;
                                        if (_5106.y < 0.0)
                                        {
                                            _21607 = (_5106.x < 0.0) ? as_type<float>(((_4915.x | (_4915.y << 8u)) | (_4915.z << 16u)) | (_4915.w << 24u)) : as_type<float>(((_4962.x | (_4962.y << 8u)) | (_4962.z << 16u)) | (_4962.w << 24u));
                                        }
                                        else
                                        {
                                            _21607 = (_5106.x < 0.0) ? as_type<float>(((_5066.x | (_5066.y << 8u)) | (_5066.z << 16u)) | (_5066.w << 24u)) : as_type<float>(((_5019.x | (_5019.y << 8u)) | (_5019.z << 16u)) | (_5019.w << 24u));
                                        }
                                        float2 _5144 = fast::max((abs(_5106) - _5100) + float2(_21607), float2(0.0));
                                        _21608 = dot(_5144, _5144) <= (_21607 * _21607);
                                        break;
                                    } while(false);
                                    if (!_21608)
                                    {
                                        _21631 = false;
                                        _21620 = true;
                                        break;
                                    }
                                }
                                int2 _5179 = int2(_89.get_width(), _89.get_height());
                                int _5180 = _5179.x;
                                uint4 _5194 = uint4((_89.read(uint2(int2(spvSMod(_21604, _5180), _21604 / _5180)), 0) * 255.0) + float4(0.5));
                                _21604 = int(((_5194.x | (_5194.y << 8u)) | (_5194.z << 16u)) | (_5194.w << 24u));
                                continue;
                            }
                            else
                            {
                                _21631 = _21633;
                                _21620 = false;
                                break;
                            }
                        }
                        if (_21620)
                        {
                            _21630 = _21631;
                            break;
                        }
                        _21630 = true;
                        break;
                    } while(false);
                    if (_21630)
                    {
                        _21754 = _21603 + 0.25;
                    }
                    else
                    {
                        _21754 = _21603;
                    }
                }
                _21677 = _21603;
                break;
            } while(false);
            float _1382 = fast::min(_21799, _21677);
            if (_1382 <= 0.0)
            {
                discard_fragment();
            }
            int _1390 = in.m_479 + 2;
            int2 _5220 = int2(_89.get_width(), _89.get_height());
            int _5221 = _5220.x;
            uint4 _5235 = uint4((_89.read(uint2(int2(spvSMod(_1390, _5221), _1390 / _5221)), 0) * 255.0) + float4(0.5));
            int _1393 = int(((_5235.x | (_5235.y << 8u)) | (_5235.z << 16u)) | (_5235.w << 24u));
            float4 _21689;
            do
            {
                int2 _5437 = int2(_89.get_width(), _89.get_height());
                int _5438 = _5437.x;
                uint4 _5452 = uint4((_89.read(uint2(int2(spvSMod(_1393, _5438), _1393 / _5438)), 0) * 255.0) + float4(0.5));
                int _5267 = int(((_5452.x | (_5452.y << 8u)) | (_5452.z << 16u)) | (_5452.w << 24u));
                if (_5267 == 0)
                {
                    int _5272 = _1393 + 1;
                    int2 _5466 = int2(_89.get_width(), _89.get_height());
                    int _5467 = _5466.x;
                    _21689 = float4(uint4((_89.read(uint2(int2(spvSMod(_5272, _5467), _5272 / _5467)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _5277 = _1393 + 1;
                int2 _5523 = int2(_89.get_width(), _89.get_height());
                int _5524 = _5523.x;
                uint4 _5538 = uint4((_89.read(uint2(int2(spvSMod(_5277, _5524), _5277 / _5524)), 0) * 255.0) + float4(0.5));
                int _5489 = _1393 + 2;
                int2 _5570 = int2(_89.get_width(), _89.get_height());
                int _5571 = _5570.x;
                uint4 _5585 = uint4((_89.read(uint2(int2(spvSMod(_5489, _5571), _5489 / _5571)), 0) * 255.0) + float4(0.5));
                float2 _5279 = in.m_308 - float2(as_type<float>(((_5538.x | (_5538.y << 8u)) | (_5538.z << 16u)) | (_5538.w << 24u)), as_type<float>(((_5585.x | (_5585.y << 8u)) | (_5585.z << 16u)) | (_5585.w << 24u)));
                int _5281 = _1393 + 3;
                int2 _5627 = int2(_89.get_width(), _89.get_height());
                int _5628 = _5627.x;
                uint4 _5642 = uint4((_89.read(uint2(int2(spvSMod(_5281, _5628), _5281 / _5628)), 0) * 255.0) + float4(0.5));
                float _5601 = as_type<float>(((_5642.x | (_5642.y << 8u)) | (_5642.z << 16u)) | (_5642.w << 24u));
                int _5593 = _1393 + 4;
                int2 _5674 = int2(_89.get_width(), _89.get_height());
                int _5675 = _5674.x;
                uint4 _5689 = uint4((_89.read(uint2(int2(spvSMod(_5593, _5675), _5593 / _5675)), 0) * 255.0) + float4(0.5));
                float _21678;
                if (_5267 == 1)
                {
                    _21678 = dot(_5279, float2(_5601, as_type<float>(((_5689.x | (_5689.y << 8u)) | (_5689.z << 16u)) | (_5689.w << 24u))));
                }
                else
                {
                    float _21679;
                    if (_5267 == 2)
                    {
                        _21679 = length(_5279) * _5601;
                    }
                    else
                    {
                        _21679 = fract(((precise::atan2(_5279.y, _5279.x) * 0.15915493667125701904296875) + 0.5) - _5601);
                    }
                    _21678 = _21679;
                }
                int _5313 = _1393 + 5;
                int2 _5715 = int2(_89.get_width(), _89.get_height());
                int _5716 = _5715.x;
                uint4 _5730 = uint4((_89.read(uint2(int2(spvSMod(_5313, _5716), _5313 / _5716)), 0) * 255.0) + float4(0.5));
                int _5315 = int(((_5730.x | (_5730.y << 8u)) | (_5730.z << 16u)) | (_5730.w << 24u));
                float _21680;
                if (_5315 == 1)
                {
                    _21680 = fract(_21678);
                }
                else
                {
                    _21680 = _21678;
                }
                float _21681;
                if (_5315 == 2)
                {
                    _21681 = 1.0 - abs(mod(_21680, 2.0) - 1.0);
                }
                else
                {
                    _21681 = _21680;
                }
                int _5332 = _1393 + 6;
                int2 _5756 = int2(_89.get_width(), _89.get_height());
                int _5757 = _5756.x;
                uint4 _5771 = uint4((_89.read(uint2(int2(spvSMod(_5332, _5757), _5332 / _5757)), 0) * 255.0) + float4(0.5));
                int _5334 = int(((_5771.x | (_5771.y << 8u)) | (_5771.z << 16u)) | (_5771.w << 24u));
                int _5336 = _1393 + 7;
                if (_5334 == 0)
                {
                    _21689 = float4(0.0);
                    break;
                }
                if ((_5334 == 1) || (_21681 <= 0.0))
                {
                    int _5348 = _1393 + 8;
                    int2 _5785 = int2(_89.get_width(), _89.get_height());
                    int _5786 = _5785.x;
                    _21689 = float4(uint4((_89.read(uint2(int2(spvSMod(_5348, _5786), _5348 / _5786)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_21681 >= 1.0)
                {
                    int _5358 = (_5336 + (2 * _5334)) - 1;
                    int2 _5814 = int2(_89.get_width(), _89.get_height());
                    int _5815 = _5814.x;
                    _21689 = float4(uint4((_89.read(uint2(int2(spvSMod(_5358, _5815), _5358 / _5815)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _21684;
                _21684 = _5336;
                int _21682 = 1;
                for (;;)
                {
                    bool _5366 = _21682 < (_5334 - 1);
                    bool _5374;
                    if (_5366)
                    {
                        int _5370 = _21684 + 2;
                        int2 _5861 = int2(_89.get_width(), _89.get_height());
                        int _5862 = _5861.x;
                        uint4 _5876 = uint4((_89.read(uint2(int2(spvSMod(_5370, _5862), _5370 / _5862)), 0) * 255.0) + float4(0.5));
                        _5374 = _21681 > as_type<float>(((_5876.x | (_5876.y << 8u)) | (_5876.z << 16u)) | (_5876.w << 24u));
                    }
                    else
                    {
                        _5374 = _5366;
                    }
                    if (_5374)
                    {
                        _21684 += 2;
                        _21682++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _5908 = int2(_89.get_width(), _89.get_height());
                int _5909 = _5908.x;
                uint4 _5923 = uint4((_89.read(uint2(int2(spvSMod(_21684, _5909), _21684 / _5909)), 0) * 255.0) + float4(0.5));
                float _5882 = as_type<float>(((_5923.x | (_5923.y << 8u)) | (_5923.z << 16u)) | (_5923.w << 24u));
                int _5385 = _21684 + 2;
                int2 _5955 = int2(_89.get_width(), _89.get_height());
                int _5956 = _5955.x;
                uint4 _5970 = uint4((_89.read(uint2(int2(spvSMod(_5385, _5956), _5385 / _5956)), 0) * 255.0) + float4(0.5));
                float _5929 = as_type<float>(((_5970.x | (_5970.y << 8u)) | (_5970.z << 16u)) | (_5970.w << 24u));
                int _5388 = _21684 + 1;
                int2 _5984 = int2(_89.get_width(), _89.get_height());
                int _5985 = _5984.x;
                int _5391 = _21684 + 3;
                int2 _6013 = int2(_89.get_width(), _89.get_height());
                int _6014 = _6013.x;
                float _21687;
                if (_5929 > _5882)
                {
                    _21687 = fast::clamp((_21681 - _5882) / (_5929 - _5882), 0.0, 1.0);
                }
                else
                {
                    _21687 = 0.0;
                }
                _21689 = mix(float4(uint4((_89.read(uint2(int2(spvSMod(_5388, _5985), _5388 / _5985)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_89.read(uint2(int2(spvSMod(_5391, _6014), _5391 / _6014)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21687));
                break;
            } while(false);
            int _1401 = in.m_479 + 3;
            int2 _6060 = int2(_89.get_width(), _89.get_height());
            int _6061 = _6060.x;
            uint4 _6075 = uint4((_89.read(uint2(int2(spvSMod(_1401, _6061), _1401 / _6061)), 0) * 255.0) + float4(0.5));
            out.m_1291 = float4(_21689.xyz, (_21689.w * as_type<float>(((_6075.x | (_6075.y << 8u)) | (_6075.z << 16u)) | (_6075.w << 24u))) * _1382);
            break;
        }
        if (_1204 || (_1202 == 1))
        {
            int _1421 = in.m_479 + 4;
            int2 _6138 = int2(_89.get_width(), _89.get_height());
            int _6139 = _6138.x;
            uint4 _6153 = uint4((_89.read(uint2(int2(spvSMod(_1421, _6139), _1421 / _6139)), 0) * 255.0) + float4(0.5));
            int _6104 = in.m_479 + 5;
            int2 _6185 = int2(_89.get_width(), _89.get_height());
            int _6186 = _6185.x;
            uint4 _6200 = uint4((_89.read(uint2(int2(spvSMod(_6104, _6186), _6104 / _6186)), 0) * 255.0) + float4(0.5));
            int _6087 = in.m_479 + 6;
            int2 _6242 = int2(_89.get_width(), _89.get_height());
            int _6243 = _6242.x;
            uint4 _6257 = uint4((_89.read(uint2(int2(spvSMod(_6087, _6243), _6087 / _6243)), 0) * 255.0) + float4(0.5));
            int _6208 = in.m_479 + 7;
            int2 _6289 = int2(_89.get_width(), _89.get_height());
            int _6290 = _6289.x;
            uint4 _6304 = uint4((_89.read(uint2(int2(spvSMod(_6208, _6290), _6208 / _6290)), 0) * 255.0) + float4(0.5));
            int _6094 = in.m_479 + 8;
            int2 _6346 = int2(_89.get_width(), _89.get_height());
            int _6347 = _6346.x;
            uint4 _6361 = uint4((_89.read(uint2(int2(spvSMod(_6094, _6347), _6094 / _6347)), 0) * 255.0) + float4(0.5));
            int _6312 = in.m_479 + 9;
            int2 _6393 = int2(_89.get_width(), _89.get_height());
            int _6394 = _6393.x;
            uint4 _6408 = uint4((_89.read(uint2(int2(spvSMod(_6312, _6394), _6312 / _6394)), 0) * 255.0) + float4(0.5));
            float2 _6096 = ((float2(as_type<float>(((_6153.x | (_6153.y << 8u)) | (_6153.z << 16u)) | (_6153.w << 24u)), as_type<float>(((_6200.x | (_6200.y << 8u)) | (_6200.z << 16u)) | (_6200.w << 24u))) * in.m_308.x) + (float2(as_type<float>(((_6257.x | (_6257.y << 8u)) | (_6257.z << 16u)) | (_6257.w << 24u)), as_type<float>(((_6304.x | (_6304.y << 8u)) | (_6304.z << 16u)) | (_6304.w << 24u))) * in.m_308.y)) + float2(as_type<float>(((_6361.x | (_6361.y << 8u)) | (_6361.z << 16u)) | (_6361.w << 24u)), as_type<float>(((_6408.x | (_6408.y << 8u)) | (_6408.z << 16u)) | (_6408.w << 24u)));
            int2 _6464 = int2(_89.get_width(), _89.get_height());
            int _6465 = _6464.x;
            uint4 _6479 = uint4((_89.read(uint2(int2(spvSMod(_1297, _6465), _1297 / _6465)), 0) * 255.0) + float4(0.5));
            int _6430 = in.m_479 + 11;
            int2 _6511 = int2(_89.get_width(), _89.get_height());
            int _6512 = _6511.x;
            uint4 _6526 = uint4((_89.read(uint2(int2(spvSMod(_6430, _6512), _6430 / _6512)), 0) * 255.0) + float4(0.5));
            int _6416 = in.m_479 + 12;
            int2 _6568 = int2(_89.get_width(), _89.get_height());
            int _6569 = _6568.x;
            uint4 _6583 = uint4((_89.read(uint2(int2(spvSMod(_6416, _6569), _6416 / _6569)), 0) * 255.0) + float4(0.5));
            int _6534 = in.m_479 + 13;
            int2 _6615 = int2(_89.get_width(), _89.get_height());
            int _6616 = _6615.x;
            uint4 _6630 = uint4((_89.read(uint2(int2(spvSMod(_6534, _6616), _6534 / _6616)), 0) * 255.0) + float4(0.5));
            float4 _6422 = float4(as_type<float>(((_6479.x | (_6479.y << 8u)) | (_6479.z << 16u)) | (_6479.w << 24u)), as_type<float>(((_6526.x | (_6526.y << 8u)) | (_6526.z << 16u)) | (_6526.w << 24u)), as_type<float>(((_6583.x | (_6583.y << 8u)) | (_6583.z << 16u)) | (_6583.w << 24u)), as_type<float>(((_6630.x | (_6630.y << 8u)) | (_6630.z << 16u)) | (_6630.w << 24u)));
            float _21501;
            if (_1204)
            {
                float2 _1437 = fast::max(fwidth(_6096), float2(9.9999997473787516355514526367188e-05));
                float2 _1447 = fast::min(_6096 - _6422.xy, _6422.zw - _6096);
                _21501 = fast::clamp((_1447.x / _1437.x) + 0.5, 0.0, 1.0) * fast::clamp((_1447.y / _1437.y) + 0.5, 0.0, 1.0);
            }
            else
            {
                int _1467 = in.m_479 + 14;
                int2 _6686 = int2(_89.get_width(), _89.get_height());
                int _6687 = _6686.x;
                uint4 _6701 = uint4((_89.read(uint2(int2(spvSMod(_1467, _6687), _1467 / _6687)), 0) * 255.0) + float4(0.5));
                int _6652 = in.m_479 + 15;
                int2 _6733 = int2(_89.get_width(), _89.get_height());
                int _6734 = _6733.x;
                uint4 _6748 = uint4((_89.read(uint2(int2(spvSMod(_6652, _6734), _6652 / _6734)), 0) * 255.0) + float4(0.5));
                int _6638 = in.m_479 + 16;
                int2 _6790 = int2(_89.get_width(), _89.get_height());
                int _6791 = _6790.x;
                uint4 _6805 = uint4((_89.read(uint2(int2(spvSMod(_6638, _6791), _6638 / _6791)), 0) * 255.0) + float4(0.5));
                int _6756 = in.m_479 + 17;
                int2 _6837 = int2(_89.get_width(), _89.get_height());
                int _6838 = _6837.x;
                uint4 _6852 = uint4((_89.read(uint2(int2(spvSMod(_6756, _6838), _6756 / _6838)), 0) * 255.0) + float4(0.5));
                float2 _6867 = (_6422.zw - _6422.xy) * 0.5;
                float2 _6873 = _6096 - (_6422.xy + _6867);
                float _21500;
                if (_6873.y < 0.0)
                {
                    _21500 = (_6873.x < 0.0) ? as_type<float>(((_6701.x | (_6701.y << 8u)) | (_6701.z << 16u)) | (_6701.w << 24u)) : as_type<float>(((_6748.x | (_6748.y << 8u)) | (_6748.z << 16u)) | (_6748.w << 24u));
                }
                else
                {
                    _21500 = (_6873.x < 0.0) ? as_type<float>(((_6852.x | (_6852.y << 8u)) | (_6852.z << 16u)) | (_6852.w << 24u)) : as_type<float>(((_6805.x | (_6805.y << 8u)) | (_6805.z << 16u)) | (_6805.w << 24u));
                }
                float2 _6909 = (abs(_6873) - _6867) + float2(_21500);
                float _6922 = (length(fast::max(_6909, float2(0.0))) + fast::min(fast::max(_6909.x, _6909.y), 0.0)) - _21500;
                _21501 = fast::clamp(0.5 - (_6922 / fast::max(fwidth(_6922), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
            }
            if (_21501 <= 0.0)
            {
                discard_fragment();
            }
            float _21574;
            do
            {
                int _6934 = in.m_479 + 1;
                int2 _6995 = int2(_89.get_width(), _89.get_height());
                int _6996 = _6995.x;
                uint4 _7010 = uint4((_89.read(uint2(int2(spvSMod(_6934, _6996), _6934 / _6996)), 0) * 255.0) + float4(0.5));
                if (int(((_7010.x | (_7010.y << 8u)) | (_7010.z << 16u)) | (_7010.w << 24u)) == 0)
                {
                    _21574 = 1.0;
                    break;
                }
                float _21503;
                _21503 = 0.0;
                bool _21530;
                float _21741;
                bool _21533;
                for (int _21502 = 0; _21502 < 4; _21533 = _21530, _21503 = _21741, _21502++)
                {
                    float2 _6957 = in.m_308 + ((float2(float(_21502 & 1), float(_21502 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _7186 = int2(_89.get_width(), _89.get_height());
                        int _7187 = _7186.x;
                        uint4 _7201 = uint4((_89.read(uint2(int2(spvSMod(_6934, _7187), _6934 / _7187)), 0) * 255.0) + float4(0.5));
                        int _7039 = int(((_7201.x | (_7201.y << 8u)) | (_7201.z << 16u)) | (_7201.w << 24u));
                        bool _21520;
                        bool _21531;
                        int _21504 = _7039;
                        for (;;)
                        {
                            if (_21504 != 0)
                            {
                                int _7046 = _21504 + 2;
                                int2 _7264 = int2(_89.get_width(), _89.get_height());
                                int _7265 = _7264.x;
                                uint4 _7279 = uint4((_89.read(uint2(int2(spvSMod(_7046, _7265), _7046 / _7265)), 0) * 255.0) + float4(0.5));
                                int _7230 = _21504 + 3;
                                int2 _7311 = int2(_89.get_width(), _89.get_height());
                                int _7312 = _7311.x;
                                uint4 _7326 = uint4((_89.read(uint2(int2(spvSMod(_7230, _7312), _7230 / _7312)), 0) * 255.0) + float4(0.5));
                                int _7213 = _21504 + 4;
                                int2 _7368 = int2(_89.get_width(), _89.get_height());
                                int _7369 = _7368.x;
                                uint4 _7383 = uint4((_89.read(uint2(int2(spvSMod(_7213, _7369), _7213 / _7369)), 0) * 255.0) + float4(0.5));
                                int _7334 = _21504 + 5;
                                int2 _7415 = int2(_89.get_width(), _89.get_height());
                                int _7416 = _7415.x;
                                uint4 _7430 = uint4((_89.read(uint2(int2(spvSMod(_7334, _7416), _7334 / _7416)), 0) * 255.0) + float4(0.5));
                                int _7220 = _21504 + 6;
                                int2 _7472 = int2(_89.get_width(), _89.get_height());
                                int _7473 = _7472.x;
                                uint4 _7487 = uint4((_89.read(uint2(int2(spvSMod(_7220, _7473), _7220 / _7473)), 0) * 255.0) + float4(0.5));
                                int _7438 = _21504 + 7;
                                int2 _7519 = int2(_89.get_width(), _89.get_height());
                                int _7520 = _7519.x;
                                uint4 _7534 = uint4((_89.read(uint2(int2(spvSMod(_7438, _7520), _7438 / _7520)), 0) * 255.0) + float4(0.5));
                                float2 _7222 = ((float2(as_type<float>(((_7279.x | (_7279.y << 8u)) | (_7279.z << 16u)) | (_7279.w << 24u)), as_type<float>(((_7326.x | (_7326.y << 8u)) | (_7326.z << 16u)) | (_7326.w << 24u))) * _6957.x) + (float2(as_type<float>(((_7383.x | (_7383.y << 8u)) | (_7383.z << 16u)) | (_7383.w << 24u)), as_type<float>(((_7430.x | (_7430.y << 8u)) | (_7430.z << 16u)) | (_7430.w << 24u))) * _6957.y)) + float2(as_type<float>(((_7487.x | (_7487.y << 8u)) | (_7487.z << 16u)) | (_7487.w << 24u)), as_type<float>(((_7534.x | (_7534.y << 8u)) | (_7534.z << 16u)) | (_7534.w << 24u)));
                                int _7050 = _21504 + 1;
                                int2 _7560 = int2(_89.get_width(), _89.get_height());
                                int _7561 = _7560.x;
                                uint4 _7575 = uint4((_89.read(uint2(int2(spvSMod(_7050, _7561), _7050 / _7561)), 0) * 255.0) + float4(0.5));
                                if (int(((_7575.x | (_7575.y << 8u)) | (_7575.z << 16u)) | (_7575.w << 24u)) == 1)
                                {
                                    int _7056 = _21504 + 9;
                                    int2 _7601 = int2(_89.get_width(), _89.get_height());
                                    int _7602 = _7601.x;
                                    uint4 _7616 = uint4((_89.read(uint2(int2(spvSMod(_7056, _7602), _7056 / _7602)), 0) * 255.0) + float4(0.5));
                                    int _7058 = int(((_7616.x | (_7616.y << 8u)) | (_7616.z << 16u)) | (_7616.w << 24u));
                                    int _7060 = _21504 + 10;
                                    int _21511;
                                    _21511 = 0;
                                    int _21744;
                                    for (int _21509 = _7060; _21509 < (_7060 + (_7058 * 4)); _21511 = _21744, _21509 += 4)
                                    {
                                        int2 _7672 = int2(_89.get_width(), _89.get_height());
                                        int _7673 = _7672.x;
                                        uint4 _7687 = uint4((_89.read(uint2(int2(spvSMod(_21509, _7673), _21509 / _7673)), 0) * 255.0) + float4(0.5));
                                        float _7646 = as_type<float>(((_7687.x | (_7687.y << 8u)) | (_7687.z << 16u)) | (_7687.w << 24u));
                                        int _7638 = _21509 + 1;
                                        int2 _7719 = int2(_89.get_width(), _89.get_height());
                                        int _7720 = _7719.x;
                                        uint4 _7734 = uint4((_89.read(uint2(int2(spvSMod(_7638, _7720), _7638 / _7720)), 0) * 255.0) + float4(0.5));
                                        float _7693 = as_type<float>(((_7734.x | (_7734.y << 8u)) | (_7734.z << 16u)) | (_7734.w << 24u));
                                        int _7624 = _21509 + 2;
                                        int2 _7776 = int2(_89.get_width(), _89.get_height());
                                        int _7777 = _7776.x;
                                        uint4 _7791 = uint4((_89.read(uint2(int2(spvSMod(_7624, _7777), _7624 / _7777)), 0) * 255.0) + float4(0.5));
                                        int _7742 = _21509 + 3;
                                        int2 _7823 = int2(_89.get_width(), _89.get_height());
                                        int _7824 = _7823.x;
                                        uint4 _7838 = uint4((_89.read(uint2(int2(spvSMod(_7742, _7824), _7742 / _7824)), 0) * 255.0) + float4(0.5));
                                        float _7797 = as_type<float>(((_7838.x | (_7838.y << 8u)) | (_7838.z << 16u)) | (_7838.w << 24u));
                                        bool _7083 = (_7693 <= _7222.y) != (_7797 <= _7222.y);
                                        bool _7109;
                                        if (_7083)
                                        {
                                            _7109 = (_7646 + (((_7222.y - _7693) * (as_type<float>(((_7791.x | (_7791.y << 8u)) | (_7791.z << 16u)) | (_7791.w << 24u)) - _7646)) / (_7797 - _7693))) > _7222.x;
                                        }
                                        else
                                        {
                                            _7109 = _7083;
                                        }
                                        if (_7109)
                                        {
                                            _21744 = _21511 + ((_7797 > _7693) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _21744 = _21511;
                                        }
                                    }
                                    int _7125 = _21504 + 8;
                                    int2 _7864 = int2(_89.get_width(), _89.get_height());
                                    int _7865 = _7864.x;
                                    uint4 _7879 = uint4((_89.read(uint2(int2(spvSMod(_7125, _7865), _7125 / _7865)), 0) * 255.0) + float4(0.5));
                                    bool _21512;
                                    if ((((_7879.x | (_7879.y << 8u)) | (_7879.z << 16u)) | (_7879.w << 24u)) == 0u)
                                    {
                                        _21512 = _21511 == 0;
                                    }
                                    else
                                    {
                                        _21512 = (_21511 & 1) == 0;
                                    }
                                    if (_21512)
                                    {
                                        _21531 = false;
                                        _21520 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _7141 = _21504 + 8;
                                    int2 _7935 = int2(_89.get_width(), _89.get_height());
                                    int _7936 = _7935.x;
                                    uint4 _7950 = uint4((_89.read(uint2(int2(spvSMod(_7141, _7936), _7141 / _7936)), 0) * 255.0) + float4(0.5));
                                    int _7901 = _21504 + 9;
                                    int2 _7982 = int2(_89.get_width(), _89.get_height());
                                    int _7983 = _7982.x;
                                    uint4 _7997 = uint4((_89.read(uint2(int2(spvSMod(_7901, _7983), _7901 / _7983)), 0) * 255.0) + float4(0.5));
                                    int _7887 = _21504 + 10;
                                    int2 _8039 = int2(_89.get_width(), _89.get_height());
                                    int _8040 = _8039.x;
                                    uint4 _8054 = uint4((_89.read(uint2(int2(spvSMod(_7887, _8040), _7887 / _8040)), 0) * 255.0) + float4(0.5));
                                    int _8005 = _21504 + 11;
                                    int2 _8086 = int2(_89.get_width(), _89.get_height());
                                    int _8087 = _8086.x;
                                    uint4 _8101 = uint4((_89.read(uint2(int2(spvSMod(_8005, _8087), _8005 / _8087)), 0) * 255.0) + float4(0.5));
                                    float4 _7893 = float4(as_type<float>(((_7950.x | (_7950.y << 8u)) | (_7950.z << 16u)) | (_7950.w << 24u)), as_type<float>(((_7997.x | (_7997.y << 8u)) | (_7997.z << 16u)) | (_7997.w << 24u)), as_type<float>(((_8054.x | (_8054.y << 8u)) | (_8054.z << 16u)) | (_8054.w << 24u)), as_type<float>(((_8101.x | (_8101.y << 8u)) | (_8101.z << 16u)) | (_8101.w << 24u)));
                                    int _7144 = _21504 + 12;
                                    int2 _8157 = int2(_89.get_width(), _89.get_height());
                                    int _8158 = _8157.x;
                                    uint4 _8172 = uint4((_89.read(uint2(int2(spvSMod(_7144, _8158), _7144 / _8158)), 0) * 255.0) + float4(0.5));
                                    int _8123 = _21504 + 13;
                                    int2 _8204 = int2(_89.get_width(), _89.get_height());
                                    int _8205 = _8204.x;
                                    uint4 _8219 = uint4((_89.read(uint2(int2(spvSMod(_8123, _8205), _8123 / _8205)), 0) * 255.0) + float4(0.5));
                                    int _8109 = _21504 + 14;
                                    int2 _8261 = int2(_89.get_width(), _89.get_height());
                                    int _8262 = _8261.x;
                                    uint4 _8276 = uint4((_89.read(uint2(int2(spvSMod(_8109, _8262), _8109 / _8262)), 0) * 255.0) + float4(0.5));
                                    int _8227 = _21504 + 15;
                                    int2 _8308 = int2(_89.get_width(), _89.get_height());
                                    int _8309 = _8308.x;
                                    uint4 _8323 = uint4((_89.read(uint2(int2(spvSMod(_8227, _8309), _8227 / _8309)), 0) * 255.0) + float4(0.5));
                                    bool _21508;
                                    do
                                    {
                                        bool _8340 = any(_7222 < _7893.xy);
                                        bool _8349;
                                        if (!_8340)
                                        {
                                            _8349 = any(_7222 >= _7893.zw);
                                        }
                                        else
                                        {
                                            _8349 = _8340;
                                        }
                                        if (_8349)
                                        {
                                            _21508 = false;
                                            break;
                                        }
                                        float2 _8357 = (_7893.zw - _7893.xy) * 0.5;
                                        float2 _8363 = _7222 - (_7893.xy + _8357);
                                        float _21507;
                                        if (_8363.y < 0.0)
                                        {
                                            _21507 = (_8363.x < 0.0) ? as_type<float>(((_8172.x | (_8172.y << 8u)) | (_8172.z << 16u)) | (_8172.w << 24u)) : as_type<float>(((_8219.x | (_8219.y << 8u)) | (_8219.z << 16u)) | (_8219.w << 24u));
                                        }
                                        else
                                        {
                                            _21507 = (_8363.x < 0.0) ? as_type<float>(((_8323.x | (_8323.y << 8u)) | (_8323.z << 16u)) | (_8323.w << 24u)) : as_type<float>(((_8276.x | (_8276.y << 8u)) | (_8276.z << 16u)) | (_8276.w << 24u));
                                        }
                                        float2 _8401 = fast::max((abs(_8363) - _8357) + float2(_21507), float2(0.0));
                                        _21508 = dot(_8401, _8401) <= (_21507 * _21507);
                                        break;
                                    } while(false);
                                    if (!_21508)
                                    {
                                        _21531 = false;
                                        _21520 = true;
                                        break;
                                    }
                                }
                                int2 _8436 = int2(_89.get_width(), _89.get_height());
                                int _8437 = _8436.x;
                                uint4 _8451 = uint4((_89.read(uint2(int2(spvSMod(_21504, _8437), _21504 / _8437)), 0) * 255.0) + float4(0.5));
                                _21504 = int(((_8451.x | (_8451.y << 8u)) | (_8451.z << 16u)) | (_8451.w << 24u));
                                continue;
                            }
                            else
                            {
                                _21531 = _21533;
                                _21520 = false;
                                break;
                            }
                        }
                        if (_21520)
                        {
                            _21530 = _21531;
                            break;
                        }
                        _21530 = true;
                        break;
                    } while(false);
                    if (_21530)
                    {
                        _21741 = _21503 + 0.25;
                    }
                    else
                    {
                        _21741 = _21503;
                    }
                }
                _21574 = _21503;
                break;
            } while(false);
            float _1492 = fast::min(_21501, _21574);
            if (_1492 <= 0.0)
            {
                discard_fragment();
            }
            int _1500 = in.m_479 + 2;
            int2 _8477 = int2(_89.get_width(), _89.get_height());
            int _8478 = _8477.x;
            uint4 _8492 = uint4((_89.read(uint2(int2(spvSMod(_1500, _8478), _1500 / _8478)), 0) * 255.0) + float4(0.5));
            int _1503 = int(((_8492.x | (_8492.y << 8u)) | (_8492.z << 16u)) | (_8492.w << 24u));
            float4 _21586;
            do
            {
                int2 _8694 = int2(_89.get_width(), _89.get_height());
                int _8695 = _8694.x;
                uint4 _8709 = uint4((_89.read(uint2(int2(spvSMod(_1503, _8695), _1503 / _8695)), 0) * 255.0) + float4(0.5));
                int _8524 = int(((_8709.x | (_8709.y << 8u)) | (_8709.z << 16u)) | (_8709.w << 24u));
                if (_8524 == 0)
                {
                    int _8529 = _1503 + 1;
                    int2 _8723 = int2(_89.get_width(), _89.get_height());
                    int _8724 = _8723.x;
                    _21586 = float4(uint4((_89.read(uint2(int2(spvSMod(_8529, _8724), _8529 / _8724)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _8534 = _1503 + 1;
                int2 _8780 = int2(_89.get_width(), _89.get_height());
                int _8781 = _8780.x;
                uint4 _8795 = uint4((_89.read(uint2(int2(spvSMod(_8534, _8781), _8534 / _8781)), 0) * 255.0) + float4(0.5));
                int _8746 = _1503 + 2;
                int2 _8827 = int2(_89.get_width(), _89.get_height());
                int _8828 = _8827.x;
                uint4 _8842 = uint4((_89.read(uint2(int2(spvSMod(_8746, _8828), _8746 / _8828)), 0) * 255.0) + float4(0.5));
                float2 _8536 = in.m_308 - float2(as_type<float>(((_8795.x | (_8795.y << 8u)) | (_8795.z << 16u)) | (_8795.w << 24u)), as_type<float>(((_8842.x | (_8842.y << 8u)) | (_8842.z << 16u)) | (_8842.w << 24u)));
                int _8538 = _1503 + 3;
                int2 _8884 = int2(_89.get_width(), _89.get_height());
                int _8885 = _8884.x;
                uint4 _8899 = uint4((_89.read(uint2(int2(spvSMod(_8538, _8885), _8538 / _8885)), 0) * 255.0) + float4(0.5));
                float _8858 = as_type<float>(((_8899.x | (_8899.y << 8u)) | (_8899.z << 16u)) | (_8899.w << 24u));
                int _8850 = _1503 + 4;
                int2 _8931 = int2(_89.get_width(), _89.get_height());
                int _8932 = _8931.x;
                uint4 _8946 = uint4((_89.read(uint2(int2(spvSMod(_8850, _8932), _8850 / _8932)), 0) * 255.0) + float4(0.5));
                float _21575;
                if (_8524 == 1)
                {
                    _21575 = dot(_8536, float2(_8858, as_type<float>(((_8946.x | (_8946.y << 8u)) | (_8946.z << 16u)) | (_8946.w << 24u))));
                }
                else
                {
                    float _21576;
                    if (_8524 == 2)
                    {
                        _21576 = length(_8536) * _8858;
                    }
                    else
                    {
                        _21576 = fract(((precise::atan2(_8536.y, _8536.x) * 0.15915493667125701904296875) + 0.5) - _8858);
                    }
                    _21575 = _21576;
                }
                int _8570 = _1503 + 5;
                int2 _8972 = int2(_89.get_width(), _89.get_height());
                int _8973 = _8972.x;
                uint4 _8987 = uint4((_89.read(uint2(int2(spvSMod(_8570, _8973), _8570 / _8973)), 0) * 255.0) + float4(0.5));
                int _8572 = int(((_8987.x | (_8987.y << 8u)) | (_8987.z << 16u)) | (_8987.w << 24u));
                float _21577;
                if (_8572 == 1)
                {
                    _21577 = fract(_21575);
                }
                else
                {
                    _21577 = _21575;
                }
                float _21578;
                if (_8572 == 2)
                {
                    _21578 = 1.0 - abs(mod(_21577, 2.0) - 1.0);
                }
                else
                {
                    _21578 = _21577;
                }
                int _8589 = _1503 + 6;
                int2 _9013 = int2(_89.get_width(), _89.get_height());
                int _9014 = _9013.x;
                uint4 _9028 = uint4((_89.read(uint2(int2(spvSMod(_8589, _9014), _8589 / _9014)), 0) * 255.0) + float4(0.5));
                int _8591 = int(((_9028.x | (_9028.y << 8u)) | (_9028.z << 16u)) | (_9028.w << 24u));
                int _8593 = _1503 + 7;
                if (_8591 == 0)
                {
                    _21586 = float4(0.0);
                    break;
                }
                if ((_8591 == 1) || (_21578 <= 0.0))
                {
                    int _8605 = _1503 + 8;
                    int2 _9042 = int2(_89.get_width(), _89.get_height());
                    int _9043 = _9042.x;
                    _21586 = float4(uint4((_89.read(uint2(int2(spvSMod(_8605, _9043), _8605 / _9043)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_21578 >= 1.0)
                {
                    int _8615 = (_8593 + (2 * _8591)) - 1;
                    int2 _9071 = int2(_89.get_width(), _89.get_height());
                    int _9072 = _9071.x;
                    _21586 = float4(uint4((_89.read(uint2(int2(spvSMod(_8615, _9072), _8615 / _9072)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _21581;
                _21581 = _8593;
                int _21579 = 1;
                for (;;)
                {
                    bool _8623 = _21579 < (_8591 - 1);
                    bool _8631;
                    if (_8623)
                    {
                        int _8627 = _21581 + 2;
                        int2 _9118 = int2(_89.get_width(), _89.get_height());
                        int _9119 = _9118.x;
                        uint4 _9133 = uint4((_89.read(uint2(int2(spvSMod(_8627, _9119), _8627 / _9119)), 0) * 255.0) + float4(0.5));
                        _8631 = _21578 > as_type<float>(((_9133.x | (_9133.y << 8u)) | (_9133.z << 16u)) | (_9133.w << 24u));
                    }
                    else
                    {
                        _8631 = _8623;
                    }
                    if (_8631)
                    {
                        _21581 += 2;
                        _21579++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _9165 = int2(_89.get_width(), _89.get_height());
                int _9166 = _9165.x;
                uint4 _9180 = uint4((_89.read(uint2(int2(spvSMod(_21581, _9166), _21581 / _9166)), 0) * 255.0) + float4(0.5));
                float _9139 = as_type<float>(((_9180.x | (_9180.y << 8u)) | (_9180.z << 16u)) | (_9180.w << 24u));
                int _8642 = _21581 + 2;
                int2 _9212 = int2(_89.get_width(), _89.get_height());
                int _9213 = _9212.x;
                uint4 _9227 = uint4((_89.read(uint2(int2(spvSMod(_8642, _9213), _8642 / _9213)), 0) * 255.0) + float4(0.5));
                float _9186 = as_type<float>(((_9227.x | (_9227.y << 8u)) | (_9227.z << 16u)) | (_9227.w << 24u));
                int _8645 = _21581 + 1;
                int2 _9241 = int2(_89.get_width(), _89.get_height());
                int _9242 = _9241.x;
                int _8648 = _21581 + 3;
                int2 _9270 = int2(_89.get_width(), _89.get_height());
                int _9271 = _9270.x;
                float _21584;
                if (_9186 > _9139)
                {
                    _21584 = fast::clamp((_21578 - _9139) / (_9186 - _9139), 0.0, 1.0);
                }
                else
                {
                    _21584 = 0.0;
                }
                _21586 = mix(float4(uint4((_89.read(uint2(int2(spvSMod(_8645, _9242), _8645 / _9242)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_89.read(uint2(int2(spvSMod(_8648, _9271), _8648 / _9271)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21584));
                break;
            } while(false);
            int _1511 = in.m_479 + 3;
            int2 _9317 = int2(_89.get_width(), _89.get_height());
            int _9318 = _9317.x;
            uint4 _9332 = uint4((_89.read(uint2(int2(spvSMod(_1511, _9318), _1511 / _9318)), 0) * 255.0) + float4(0.5));
            out.m_1291 = float4(_21586.xyz, (_21586.w * as_type<float>(((_9332.x | (_9332.y << 8u)) | (_9332.z << 16u)) | (_9332.w << 24u))) * _1492);
            break;
        }
        bool _1523 = _1202 == 4;
        bool _1525 = _1202 == 5;
        bool _1528 = _1202 == 6;
        bool _1529 = (_1523 || _1525) || _1528;
        if (_1529)
        {
            int _1534 = in.m_479 + 4;
            int2 _9395 = int2(_89.get_width(), _89.get_height());
            int _9396 = _9395.x;
            uint4 _9410 = uint4((_89.read(uint2(int2(spvSMod(_1534, _9396), _1534 / _9396)), 0) * 255.0) + float4(0.5));
            int _9361 = in.m_479 + 5;
            int2 _9442 = int2(_89.get_width(), _89.get_height());
            int _9443 = _9442.x;
            uint4 _9457 = uint4((_89.read(uint2(int2(spvSMod(_9361, _9443), _9361 / _9443)), 0) * 255.0) + float4(0.5));
            int _9344 = in.m_479 + 6;
            int2 _9499 = int2(_89.get_width(), _89.get_height());
            int _9500 = _9499.x;
            uint4 _9514 = uint4((_89.read(uint2(int2(spvSMod(_9344, _9500), _9344 / _9500)), 0) * 255.0) + float4(0.5));
            int _9465 = in.m_479 + 7;
            int2 _9546 = int2(_89.get_width(), _89.get_height());
            int _9547 = _9546.x;
            uint4 _9561 = uint4((_89.read(uint2(int2(spvSMod(_9465, _9547), _9465 / _9547)), 0) * 255.0) + float4(0.5));
            int _9351 = in.m_479 + 8;
            int2 _9603 = int2(_89.get_width(), _89.get_height());
            int _9604 = _9603.x;
            uint4 _9618 = uint4((_89.read(uint2(int2(spvSMod(_9351, _9604), _9351 / _9604)), 0) * 255.0) + float4(0.5));
            int _9569 = in.m_479 + 9;
            int2 _9650 = int2(_89.get_width(), _89.get_height());
            int _9651 = _9650.x;
            uint4 _9665 = uint4((_89.read(uint2(int2(spvSMod(_9569, _9651), _9569 / _9651)), 0) * 255.0) + float4(0.5));
            float2 _9353 = ((float2(as_type<float>(((_9410.x | (_9410.y << 8u)) | (_9410.z << 16u)) | (_9410.w << 24u)), as_type<float>(((_9457.x | (_9457.y << 8u)) | (_9457.z << 16u)) | (_9457.w << 24u))) * in.m_308.x) + (float2(as_type<float>(((_9514.x | (_9514.y << 8u)) | (_9514.z << 16u)) | (_9514.w << 24u)), as_type<float>(((_9561.x | (_9561.y << 8u)) | (_9561.z << 16u)) | (_9561.w << 24u))) * in.m_308.y)) + float2(as_type<float>(((_9618.x | (_9618.y << 8u)) | (_9618.z << 16u)) | (_9618.w << 24u)), as_type<float>(((_9665.x | (_9665.y << 8u)) | (_9665.z << 16u)) | (_9665.w << 24u)));
            int2 _9721 = int2(_89.get_width(), _89.get_height());
            int _9722 = _9721.x;
            uint4 _9736 = uint4((_89.read(uint2(int2(spvSMod(_1297, _9722), _1297 / _9722)), 0) * 255.0) + float4(0.5));
            int _9687 = in.m_479 + 11;
            int2 _9768 = int2(_89.get_width(), _89.get_height());
            int _9769 = _9768.x;
            uint4 _9783 = uint4((_89.read(uint2(int2(spvSMod(_9687, _9769), _9687 / _9769)), 0) * 255.0) + float4(0.5));
            int _9673 = in.m_479 + 12;
            int2 _9825 = int2(_89.get_width(), _89.get_height());
            int _9826 = _9825.x;
            uint4 _9840 = uint4((_89.read(uint2(int2(spvSMod(_9673, _9826), _9673 / _9826)), 0) * 255.0) + float4(0.5));
            int _9791 = in.m_479 + 13;
            int2 _9872 = int2(_89.get_width(), _89.get_height());
            int _9873 = _9872.x;
            uint4 _9887 = uint4((_89.read(uint2(int2(spvSMod(_9791, _9873), _9791 / _9873)), 0) * 255.0) + float4(0.5));
            float4 _9679 = float4(as_type<float>(((_9736.x | (_9736.y << 8u)) | (_9736.z << 16u)) | (_9736.w << 24u)), as_type<float>(((_9783.x | (_9783.y << 8u)) | (_9783.z << 16u)) | (_9783.w << 24u)), as_type<float>(((_9840.x | (_9840.y << 8u)) | (_9840.z << 16u)) | (_9840.w << 24u)), as_type<float>(((_9887.x | (_9887.y << 8u)) | (_9887.z << 16u)) | (_9887.w << 24u)));
            float2 _1545 = fwidth(_9353);
            float2 _1546 = fast::max(_1545, float2(9.9999997473787516355514526367188e-05));
            float2 _1551 = _9353 - _9679.xy;
            float2 _1556 = fast::min(_1551, _9679.zw - _9353);
            float _1572 = fast::clamp((_1556.x / _1546.x) + 0.5, 0.0, 1.0) * fast::clamp((_1556.y / _1546.y) + 0.5, 0.0, 1.0);
            if (_1572 <= 0.0)
            {
                discard_fragment();
            }
            float _21464;
            do
            {
                int _9899 = in.m_479 + 1;
                int2 _9960 = int2(_89.get_width(), _89.get_height());
                int _9961 = _9960.x;
                uint4 _9975 = uint4((_89.read(uint2(int2(spvSMod(_9899, _9961), _9899 / _9961)), 0) * 255.0) + float4(0.5));
                if (int(((_9975.x | (_9975.y << 8u)) | (_9975.z << 16u)) | (_9975.w << 24u)) == 0)
                {
                    _21464 = 1.0;
                    break;
                }
                float _21397;
                _21397 = 0.0;
                bool _21424;
                float _21728;
                bool _21427;
                for (int _21396 = 0; _21396 < 4; _21427 = _21424, _21397 = _21728, _21396++)
                {
                    float2 _9922 = in.m_308 + ((float2(float(_21396 & 1), float(_21396 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _10151 = int2(_89.get_width(), _89.get_height());
                        int _10152 = _10151.x;
                        uint4 _10166 = uint4((_89.read(uint2(int2(spvSMod(_9899, _10152), _9899 / _10152)), 0) * 255.0) + float4(0.5));
                        int _10004 = int(((_10166.x | (_10166.y << 8u)) | (_10166.z << 16u)) | (_10166.w << 24u));
                        bool _21414;
                        bool _21425;
                        int _21398 = _10004;
                        for (;;)
                        {
                            if (_21398 != 0)
                            {
                                int _10011 = _21398 + 2;
                                int2 _10229 = int2(_89.get_width(), _89.get_height());
                                int _10230 = _10229.x;
                                uint4 _10244 = uint4((_89.read(uint2(int2(spvSMod(_10011, _10230), _10011 / _10230)), 0) * 255.0) + float4(0.5));
                                int _10195 = _21398 + 3;
                                int2 _10276 = int2(_89.get_width(), _89.get_height());
                                int _10277 = _10276.x;
                                uint4 _10291 = uint4((_89.read(uint2(int2(spvSMod(_10195, _10277), _10195 / _10277)), 0) * 255.0) + float4(0.5));
                                int _10178 = _21398 + 4;
                                int2 _10333 = int2(_89.get_width(), _89.get_height());
                                int _10334 = _10333.x;
                                uint4 _10348 = uint4((_89.read(uint2(int2(spvSMod(_10178, _10334), _10178 / _10334)), 0) * 255.0) + float4(0.5));
                                int _10299 = _21398 + 5;
                                int2 _10380 = int2(_89.get_width(), _89.get_height());
                                int _10381 = _10380.x;
                                uint4 _10395 = uint4((_89.read(uint2(int2(spvSMod(_10299, _10381), _10299 / _10381)), 0) * 255.0) + float4(0.5));
                                int _10185 = _21398 + 6;
                                int2 _10437 = int2(_89.get_width(), _89.get_height());
                                int _10438 = _10437.x;
                                uint4 _10452 = uint4((_89.read(uint2(int2(spvSMod(_10185, _10438), _10185 / _10438)), 0) * 255.0) + float4(0.5));
                                int _10403 = _21398 + 7;
                                int2 _10484 = int2(_89.get_width(), _89.get_height());
                                int _10485 = _10484.x;
                                uint4 _10499 = uint4((_89.read(uint2(int2(spvSMod(_10403, _10485), _10403 / _10485)), 0) * 255.0) + float4(0.5));
                                float2 _10187 = ((float2(as_type<float>(((_10244.x | (_10244.y << 8u)) | (_10244.z << 16u)) | (_10244.w << 24u)), as_type<float>(((_10291.x | (_10291.y << 8u)) | (_10291.z << 16u)) | (_10291.w << 24u))) * _9922.x) + (float2(as_type<float>(((_10348.x | (_10348.y << 8u)) | (_10348.z << 16u)) | (_10348.w << 24u)), as_type<float>(((_10395.x | (_10395.y << 8u)) | (_10395.z << 16u)) | (_10395.w << 24u))) * _9922.y)) + float2(as_type<float>(((_10452.x | (_10452.y << 8u)) | (_10452.z << 16u)) | (_10452.w << 24u)), as_type<float>(((_10499.x | (_10499.y << 8u)) | (_10499.z << 16u)) | (_10499.w << 24u)));
                                int _10015 = _21398 + 1;
                                int2 _10525 = int2(_89.get_width(), _89.get_height());
                                int _10526 = _10525.x;
                                uint4 _10540 = uint4((_89.read(uint2(int2(spvSMod(_10015, _10526), _10015 / _10526)), 0) * 255.0) + float4(0.5));
                                if (int(((_10540.x | (_10540.y << 8u)) | (_10540.z << 16u)) | (_10540.w << 24u)) == 1)
                                {
                                    int _10021 = _21398 + 9;
                                    int2 _10566 = int2(_89.get_width(), _89.get_height());
                                    int _10567 = _10566.x;
                                    uint4 _10581 = uint4((_89.read(uint2(int2(spvSMod(_10021, _10567), _10021 / _10567)), 0) * 255.0) + float4(0.5));
                                    int _10023 = int(((_10581.x | (_10581.y << 8u)) | (_10581.z << 16u)) | (_10581.w << 24u));
                                    int _10025 = _21398 + 10;
                                    int _21405;
                                    _21405 = 0;
                                    int _21731;
                                    for (int _21403 = _10025; _21403 < (_10025 + (_10023 * 4)); _21405 = _21731, _21403 += 4)
                                    {
                                        int2 _10637 = int2(_89.get_width(), _89.get_height());
                                        int _10638 = _10637.x;
                                        uint4 _10652 = uint4((_89.read(uint2(int2(spvSMod(_21403, _10638), _21403 / _10638)), 0) * 255.0) + float4(0.5));
                                        float _10611 = as_type<float>(((_10652.x | (_10652.y << 8u)) | (_10652.z << 16u)) | (_10652.w << 24u));
                                        int _10603 = _21403 + 1;
                                        int2 _10684 = int2(_89.get_width(), _89.get_height());
                                        int _10685 = _10684.x;
                                        uint4 _10699 = uint4((_89.read(uint2(int2(spvSMod(_10603, _10685), _10603 / _10685)), 0) * 255.0) + float4(0.5));
                                        float _10658 = as_type<float>(((_10699.x | (_10699.y << 8u)) | (_10699.z << 16u)) | (_10699.w << 24u));
                                        int _10589 = _21403 + 2;
                                        int2 _10741 = int2(_89.get_width(), _89.get_height());
                                        int _10742 = _10741.x;
                                        uint4 _10756 = uint4((_89.read(uint2(int2(spvSMod(_10589, _10742), _10589 / _10742)), 0) * 255.0) + float4(0.5));
                                        int _10707 = _21403 + 3;
                                        int2 _10788 = int2(_89.get_width(), _89.get_height());
                                        int _10789 = _10788.x;
                                        uint4 _10803 = uint4((_89.read(uint2(int2(spvSMod(_10707, _10789), _10707 / _10789)), 0) * 255.0) + float4(0.5));
                                        float _10762 = as_type<float>(((_10803.x | (_10803.y << 8u)) | (_10803.z << 16u)) | (_10803.w << 24u));
                                        bool _10048 = (_10658 <= _10187.y) != (_10762 <= _10187.y);
                                        bool _10074;
                                        if (_10048)
                                        {
                                            _10074 = (_10611 + (((_10187.y - _10658) * (as_type<float>(((_10756.x | (_10756.y << 8u)) | (_10756.z << 16u)) | (_10756.w << 24u)) - _10611)) / (_10762 - _10658))) > _10187.x;
                                        }
                                        else
                                        {
                                            _10074 = _10048;
                                        }
                                        if (_10074)
                                        {
                                            _21731 = _21405 + ((_10762 > _10658) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _21731 = _21405;
                                        }
                                    }
                                    int _10090 = _21398 + 8;
                                    int2 _10829 = int2(_89.get_width(), _89.get_height());
                                    int _10830 = _10829.x;
                                    uint4 _10844 = uint4((_89.read(uint2(int2(spvSMod(_10090, _10830), _10090 / _10830)), 0) * 255.0) + float4(0.5));
                                    bool _21406;
                                    if ((((_10844.x | (_10844.y << 8u)) | (_10844.z << 16u)) | (_10844.w << 24u)) == 0u)
                                    {
                                        _21406 = _21405 == 0;
                                    }
                                    else
                                    {
                                        _21406 = (_21405 & 1) == 0;
                                    }
                                    if (_21406)
                                    {
                                        _21425 = false;
                                        _21414 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _10106 = _21398 + 8;
                                    int2 _10900 = int2(_89.get_width(), _89.get_height());
                                    int _10901 = _10900.x;
                                    uint4 _10915 = uint4((_89.read(uint2(int2(spvSMod(_10106, _10901), _10106 / _10901)), 0) * 255.0) + float4(0.5));
                                    int _10866 = _21398 + 9;
                                    int2 _10947 = int2(_89.get_width(), _89.get_height());
                                    int _10948 = _10947.x;
                                    uint4 _10962 = uint4((_89.read(uint2(int2(spvSMod(_10866, _10948), _10866 / _10948)), 0) * 255.0) + float4(0.5));
                                    int _10852 = _21398 + 10;
                                    int2 _11004 = int2(_89.get_width(), _89.get_height());
                                    int _11005 = _11004.x;
                                    uint4 _11019 = uint4((_89.read(uint2(int2(spvSMod(_10852, _11005), _10852 / _11005)), 0) * 255.0) + float4(0.5));
                                    int _10970 = _21398 + 11;
                                    int2 _11051 = int2(_89.get_width(), _89.get_height());
                                    int _11052 = _11051.x;
                                    uint4 _11066 = uint4((_89.read(uint2(int2(spvSMod(_10970, _11052), _10970 / _11052)), 0) * 255.0) + float4(0.5));
                                    float4 _10858 = float4(as_type<float>(((_10915.x | (_10915.y << 8u)) | (_10915.z << 16u)) | (_10915.w << 24u)), as_type<float>(((_10962.x | (_10962.y << 8u)) | (_10962.z << 16u)) | (_10962.w << 24u)), as_type<float>(((_11019.x | (_11019.y << 8u)) | (_11019.z << 16u)) | (_11019.w << 24u)), as_type<float>(((_11066.x | (_11066.y << 8u)) | (_11066.z << 16u)) | (_11066.w << 24u)));
                                    int _10109 = _21398 + 12;
                                    int2 _11122 = int2(_89.get_width(), _89.get_height());
                                    int _11123 = _11122.x;
                                    uint4 _11137 = uint4((_89.read(uint2(int2(spvSMod(_10109, _11123), _10109 / _11123)), 0) * 255.0) + float4(0.5));
                                    int _11088 = _21398 + 13;
                                    int2 _11169 = int2(_89.get_width(), _89.get_height());
                                    int _11170 = _11169.x;
                                    uint4 _11184 = uint4((_89.read(uint2(int2(spvSMod(_11088, _11170), _11088 / _11170)), 0) * 255.0) + float4(0.5));
                                    int _11074 = _21398 + 14;
                                    int2 _11226 = int2(_89.get_width(), _89.get_height());
                                    int _11227 = _11226.x;
                                    uint4 _11241 = uint4((_89.read(uint2(int2(spvSMod(_11074, _11227), _11074 / _11227)), 0) * 255.0) + float4(0.5));
                                    int _11192 = _21398 + 15;
                                    int2 _11273 = int2(_89.get_width(), _89.get_height());
                                    int _11274 = _11273.x;
                                    uint4 _11288 = uint4((_89.read(uint2(int2(spvSMod(_11192, _11274), _11192 / _11274)), 0) * 255.0) + float4(0.5));
                                    bool _21402;
                                    do
                                    {
                                        bool _11305 = any(_10187 < _10858.xy);
                                        bool _11314;
                                        if (!_11305)
                                        {
                                            _11314 = any(_10187 >= _10858.zw);
                                        }
                                        else
                                        {
                                            _11314 = _11305;
                                        }
                                        if (_11314)
                                        {
                                            _21402 = false;
                                            break;
                                        }
                                        float2 _11322 = (_10858.zw - _10858.xy) * 0.5;
                                        float2 _11328 = _10187 - (_10858.xy + _11322);
                                        float _21401;
                                        if (_11328.y < 0.0)
                                        {
                                            _21401 = (_11328.x < 0.0) ? as_type<float>(((_11137.x | (_11137.y << 8u)) | (_11137.z << 16u)) | (_11137.w << 24u)) : as_type<float>(((_11184.x | (_11184.y << 8u)) | (_11184.z << 16u)) | (_11184.w << 24u));
                                        }
                                        else
                                        {
                                            _21401 = (_11328.x < 0.0) ? as_type<float>(((_11288.x | (_11288.y << 8u)) | (_11288.z << 16u)) | (_11288.w << 24u)) : as_type<float>(((_11241.x | (_11241.y << 8u)) | (_11241.z << 16u)) | (_11241.w << 24u));
                                        }
                                        float2 _11366 = fast::max((abs(_11328) - _11322) + float2(_21401), float2(0.0));
                                        _21402 = dot(_11366, _11366) <= (_21401 * _21401);
                                        break;
                                    } while(false);
                                    if (!_21402)
                                    {
                                        _21425 = false;
                                        _21414 = true;
                                        break;
                                    }
                                }
                                int2 _11401 = int2(_89.get_width(), _89.get_height());
                                int _11402 = _11401.x;
                                uint4 _11416 = uint4((_89.read(uint2(int2(spvSMod(_21398, _11402), _21398 / _11402)), 0) * 255.0) + float4(0.5));
                                _21398 = int(((_11416.x | (_11416.y << 8u)) | (_11416.z << 16u)) | (_11416.w << 24u));
                                continue;
                            }
                            else
                            {
                                _21425 = _21427;
                                _21414 = false;
                                break;
                            }
                        }
                        if (_21414)
                        {
                            _21424 = _21425;
                            break;
                        }
                        _21424 = true;
                        break;
                    } while(false);
                    if (_21424)
                    {
                        _21728 = _21397 + 0.25;
                    }
                    else
                    {
                        _21728 = _21397;
                    }
                }
                _21464 = _21397;
                break;
            } while(false);
            float _1582 = fast::min(_1572, _21464);
            if (_1582 <= 0.0)
            {
                discard_fragment();
            }
            int _1590 = in.m_479 + 2;
            int2 _11442 = int2(_89.get_width(), _89.get_height());
            int _11443 = _11442.x;
            uint4 _11457 = uint4((_89.read(uint2(int2(spvSMod(_1590, _11443), _1590 / _11443)), 0) * 255.0) + float4(0.5));
            int _1593 = int(((_11457.x | (_11457.y << 8u)) | (_11457.z << 16u)) | (_11457.w << 24u));
            float4 _21476;
            do
            {
                int2 _11659 = int2(_89.get_width(), _89.get_height());
                int _11660 = _11659.x;
                uint4 _11674 = uint4((_89.read(uint2(int2(spvSMod(_1593, _11660), _1593 / _11660)), 0) * 255.0) + float4(0.5));
                int _11489 = int(((_11674.x | (_11674.y << 8u)) | (_11674.z << 16u)) | (_11674.w << 24u));
                if (_11489 == 0)
                {
                    int _11494 = _1593 + 1;
                    int2 _11688 = int2(_89.get_width(), _89.get_height());
                    int _11689 = _11688.x;
                    _21476 = float4(uint4((_89.read(uint2(int2(spvSMod(_11494, _11689), _11494 / _11689)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _11499 = _1593 + 1;
                int2 _11745 = int2(_89.get_width(), _89.get_height());
                int _11746 = _11745.x;
                uint4 _11760 = uint4((_89.read(uint2(int2(spvSMod(_11499, _11746), _11499 / _11746)), 0) * 255.0) + float4(0.5));
                int _11711 = _1593 + 2;
                int2 _11792 = int2(_89.get_width(), _89.get_height());
                int _11793 = _11792.x;
                uint4 _11807 = uint4((_89.read(uint2(int2(spvSMod(_11711, _11793), _11711 / _11793)), 0) * 255.0) + float4(0.5));
                float2 _11501 = in.m_308 - float2(as_type<float>(((_11760.x | (_11760.y << 8u)) | (_11760.z << 16u)) | (_11760.w << 24u)), as_type<float>(((_11807.x | (_11807.y << 8u)) | (_11807.z << 16u)) | (_11807.w << 24u)));
                int _11503 = _1593 + 3;
                int2 _11849 = int2(_89.get_width(), _89.get_height());
                int _11850 = _11849.x;
                uint4 _11864 = uint4((_89.read(uint2(int2(spvSMod(_11503, _11850), _11503 / _11850)), 0) * 255.0) + float4(0.5));
                float _11823 = as_type<float>(((_11864.x | (_11864.y << 8u)) | (_11864.z << 16u)) | (_11864.w << 24u));
                int _11815 = _1593 + 4;
                int2 _11896 = int2(_89.get_width(), _89.get_height());
                int _11897 = _11896.x;
                uint4 _11911 = uint4((_89.read(uint2(int2(spvSMod(_11815, _11897), _11815 / _11897)), 0) * 255.0) + float4(0.5));
                float _21465;
                if (_11489 == 1)
                {
                    _21465 = dot(_11501, float2(_11823, as_type<float>(((_11911.x | (_11911.y << 8u)) | (_11911.z << 16u)) | (_11911.w << 24u))));
                }
                else
                {
                    float _21466;
                    if (_11489 == 2)
                    {
                        _21466 = length(_11501) * _11823;
                    }
                    else
                    {
                        _21466 = fract(((precise::atan2(_11501.y, _11501.x) * 0.15915493667125701904296875) + 0.5) - _11823);
                    }
                    _21465 = _21466;
                }
                int _11535 = _1593 + 5;
                int2 _11937 = int2(_89.get_width(), _89.get_height());
                int _11938 = _11937.x;
                uint4 _11952 = uint4((_89.read(uint2(int2(spvSMod(_11535, _11938), _11535 / _11938)), 0) * 255.0) + float4(0.5));
                int _11537 = int(((_11952.x | (_11952.y << 8u)) | (_11952.z << 16u)) | (_11952.w << 24u));
                float _21467;
                if (_11537 == 1)
                {
                    _21467 = fract(_21465);
                }
                else
                {
                    _21467 = _21465;
                }
                float _21468;
                if (_11537 == 2)
                {
                    _21468 = 1.0 - abs(mod(_21467, 2.0) - 1.0);
                }
                else
                {
                    _21468 = _21467;
                }
                int _11554 = _1593 + 6;
                int2 _11978 = int2(_89.get_width(), _89.get_height());
                int _11979 = _11978.x;
                uint4 _11993 = uint4((_89.read(uint2(int2(spvSMod(_11554, _11979), _11554 / _11979)), 0) * 255.0) + float4(0.5));
                int _11556 = int(((_11993.x | (_11993.y << 8u)) | (_11993.z << 16u)) | (_11993.w << 24u));
                int _11558 = _1593 + 7;
                if (_11556 == 0)
                {
                    _21476 = float4(0.0);
                    break;
                }
                if ((_11556 == 1) || (_21468 <= 0.0))
                {
                    int _11570 = _1593 + 8;
                    int2 _12007 = int2(_89.get_width(), _89.get_height());
                    int _12008 = _12007.x;
                    _21476 = float4(uint4((_89.read(uint2(int2(spvSMod(_11570, _12008), _11570 / _12008)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_21468 >= 1.0)
                {
                    int _11580 = (_11558 + (2 * _11556)) - 1;
                    int2 _12036 = int2(_89.get_width(), _89.get_height());
                    int _12037 = _12036.x;
                    _21476 = float4(uint4((_89.read(uint2(int2(spvSMod(_11580, _12037), _11580 / _12037)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _21471;
                _21471 = _11558;
                int _21469 = 1;
                for (;;)
                {
                    bool _11588 = _21469 < (_11556 - 1);
                    bool _11596;
                    if (_11588)
                    {
                        int _11592 = _21471 + 2;
                        int2 _12083 = int2(_89.get_width(), _89.get_height());
                        int _12084 = _12083.x;
                        uint4 _12098 = uint4((_89.read(uint2(int2(spvSMod(_11592, _12084), _11592 / _12084)), 0) * 255.0) + float4(0.5));
                        _11596 = _21468 > as_type<float>(((_12098.x | (_12098.y << 8u)) | (_12098.z << 16u)) | (_12098.w << 24u));
                    }
                    else
                    {
                        _11596 = _11588;
                    }
                    if (_11596)
                    {
                        _21471 += 2;
                        _21469++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _12130 = int2(_89.get_width(), _89.get_height());
                int _12131 = _12130.x;
                uint4 _12145 = uint4((_89.read(uint2(int2(spvSMod(_21471, _12131), _21471 / _12131)), 0) * 255.0) + float4(0.5));
                float _12104 = as_type<float>(((_12145.x | (_12145.y << 8u)) | (_12145.z << 16u)) | (_12145.w << 24u));
                int _11607 = _21471 + 2;
                int2 _12177 = int2(_89.get_width(), _89.get_height());
                int _12178 = _12177.x;
                uint4 _12192 = uint4((_89.read(uint2(int2(spvSMod(_11607, _12178), _11607 / _12178)), 0) * 255.0) + float4(0.5));
                float _12151 = as_type<float>(((_12192.x | (_12192.y << 8u)) | (_12192.z << 16u)) | (_12192.w << 24u));
                int _11610 = _21471 + 1;
                int2 _12206 = int2(_89.get_width(), _89.get_height());
                int _12207 = _12206.x;
                int _11613 = _21471 + 3;
                int2 _12235 = int2(_89.get_width(), _89.get_height());
                int _12236 = _12235.x;
                float _21474;
                if (_12151 > _12104)
                {
                    _21474 = fast::clamp((_21468 - _12104) / (_12151 - _12104), 0.0, 1.0);
                }
                else
                {
                    _21474 = 0.0;
                }
                _21476 = mix(float4(uint4((_89.read(uint2(int2(spvSMod(_11610, _12207), _11610 / _12207)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_89.read(uint2(int2(spvSMod(_11613, _12236), _11613 / _12236)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21474));
                break;
            } while(false);
            int _1598 = in.m_479 + 14;
            int2 _12306 = int2(_89.get_width(), _89.get_height());
            int _12307 = _12306.x;
            uint4 _12321 = uint4((_89.read(uint2(int2(spvSMod(_1598, _12307), _1598 / _12307)), 0) * 255.0) + float4(0.5));
            int _12272 = in.m_479 + 15;
            int2 _12353 = int2(_89.get_width(), _89.get_height());
            int _12354 = _12353.x;
            uint4 _12368 = uint4((_89.read(uint2(int2(spvSMod(_12272, _12354), _12272 / _12354)), 0) * 255.0) + float4(0.5));
            int _12258 = in.m_479 + 16;
            int2 _12410 = int2(_89.get_width(), _89.get_height());
            int _12411 = _12410.x;
            uint4 _12425 = uint4((_89.read(uint2(int2(spvSMod(_12258, _12411), _12258 / _12411)), 0) * 255.0) + float4(0.5));
            int _12376 = in.m_479 + 17;
            int2 _12457 = int2(_89.get_width(), _89.get_height());
            int _12458 = _12457.x;
            uint4 _12472 = uint4((_89.read(uint2(int2(spvSMod(_12376, _12458), _12376 / _12458)), 0) * 255.0) + float4(0.5));
            float4 _12264 = float4(as_type<float>(((_12321.x | (_12321.y << 8u)) | (_12321.z << 16u)) | (_12321.w << 24u)), as_type<float>(((_12368.x | (_12368.y << 8u)) | (_12368.z << 16u)) | (_12368.w << 24u)), as_type<float>(((_12425.x | (_12425.y << 8u)) | (_12425.z << 16u)) | (_12425.w << 24u)), as_type<float>(((_12472.x | (_12472.y << 8u)) | (_12472.z << 16u)) | (_12472.w << 24u)));
            float2 _1610 = _9679.zw - _9679.xy;
            float4 _21479;
            if (_1528)
            {
                float4 _21478;
                do
                {
                    float2 _12519 = fast::max(_1610, float2(9.9999997473787516355514526367188e-05));
                    int _12527 = in.m_479 + 39;
                    int2 _12760 = int2(_89.get_width(), _89.get_height());
                    int _12761 = _12760.x;
                    uint4 _12775 = uint4((_89.read(uint2(int2(spvSMod(_12527, _12761), _12527 / _12761)), 0) * 255.0) + float4(0.5));
                    int _12726 = in.m_479 + 40;
                    int2 _12807 = int2(_89.get_width(), _89.get_height());
                    int _12808 = _12807.x;
                    uint4 _12822 = uint4((_89.read(uint2(int2(spvSMod(_12726, _12808), _12726 / _12808)), 0) * 255.0) + float4(0.5));
                    float2 _12534 = (_1551 / _12519) - (float2(as_type<float>(((_12775.x | (_12775.y << 8u)) | (_12775.z << 16u)) | (_12775.w << 24u)), as_type<float>(((_12822.x | (_12822.y << 8u)) | (_12822.z << 16u)) | (_12822.w << 24u))) / fast::max(_12519, float2(1.0)));
                    bool _12537 = any(_12534 < float2(0.0));
                    bool _12544;
                    if (!_12537)
                    {
                        _12544 = any(_12534 > float2(1.0));
                    }
                    else
                    {
                        _12544 = _12537;
                    }
                    if (_12544)
                    {
                        _21478 = float4(0.0);
                        break;
                    }
                    float4 _12554 = _978.sample(_978Smplr, mix(_12264.xy, _12264.zw, _12534));
                    int _12556 = in.m_479 + 18;
                    int2 _12848 = int2(_89.get_width(), _89.get_height());
                    int _12849 = _12848.x;
                    uint4 _12863 = uint4((_89.read(uint2(int2(spvSMod(_12556, _12849), _12556 / _12849)), 0) * 255.0) + float4(0.5));
                    if (int(((_12863.x | (_12863.y << 8u)) | (_12863.z << 16u)) | (_12863.w << 24u)) == 0)
                    {
                        _21478 = _12554;
                        break;
                    }
                    float _12564 = _12554.w;
                    float3 _21477;
                    if (_12564 > 9.9999997473787516355514526367188e-05)
                    {
                        _21477 = _12554.xyz / float3(_12564);
                    }
                    else
                    {
                        _21477 = float3(0.0);
                    }
                    int _12577 = in.m_479 + 19;
                    int2 _12895 = int2(_89.get_width(), _89.get_height());
                    int _12896 = _12895.x;
                    uint4 _12910 = uint4((_89.read(uint2(int2(spvSMod(_12577, _12896), _12577 / _12896)), 0) * 255.0) + float4(0.5));
                    int _12585 = in.m_479 + 20;
                    int2 _12942 = int2(_89.get_width(), _89.get_height());
                    int _12943 = _12942.x;
                    uint4 _12957 = uint4((_89.read(uint2(int2(spvSMod(_12585, _12943), _12585 / _12943)), 0) * 255.0) + float4(0.5));
                    int _12592 = in.m_479 + 21;
                    int2 _12989 = int2(_89.get_width(), _89.get_height());
                    int _12990 = _12989.x;
                    uint4 _13004 = uint4((_89.read(uint2(int2(spvSMod(_12592, _12990), _12592 / _12990)), 0) * 255.0) + float4(0.5));
                    int _12599 = in.m_479 + 22;
                    int2 _13036 = int2(_89.get_width(), _89.get_height());
                    int _13037 = _13036.x;
                    uint4 _13051 = uint4((_89.read(uint2(int2(spvSMod(_12599, _13037), _12599 / _13037)), 0) * 255.0) + float4(0.5));
                    int _12605 = in.m_479 + 23;
                    int2 _13083 = int2(_89.get_width(), _89.get_height());
                    int _13084 = _13083.x;
                    uint4 _13098 = uint4((_89.read(uint2(int2(spvSMod(_12605, _13084), _12605 / _13084)), 0) * 255.0) + float4(0.5));
                    int _12609 = in.m_479 + 24;
                    int2 _13130 = int2(_89.get_width(), _89.get_height());
                    int _13131 = _13130.x;
                    uint4 _13145 = uint4((_89.read(uint2(int2(spvSMod(_12609, _13131), _12609 / _13131)), 0) * 255.0) + float4(0.5));
                    int _12615 = in.m_479 + 25;
                    int2 _13177 = int2(_89.get_width(), _89.get_height());
                    int _13178 = _13177.x;
                    uint4 _13192 = uint4((_89.read(uint2(int2(spvSMod(_12615, _13178), _12615 / _13178)), 0) * 255.0) + float4(0.5));
                    int _12622 = in.m_479 + 26;
                    int2 _13224 = int2(_89.get_width(), _89.get_height());
                    int _13225 = _13224.x;
                    uint4 _13239 = uint4((_89.read(uint2(int2(spvSMod(_12622, _13225), _12622 / _13225)), 0) * 255.0) + float4(0.5));
                    int _12629 = in.m_479 + 27;
                    int2 _13271 = int2(_89.get_width(), _89.get_height());
                    int _13272 = _13271.x;
                    uint4 _13286 = uint4((_89.read(uint2(int2(spvSMod(_12629, _13272), _12629 / _13272)), 0) * 255.0) + float4(0.5));
                    int _12635 = in.m_479 + 28;
                    int2 _13318 = int2(_89.get_width(), _89.get_height());
                    int _13319 = _13318.x;
                    uint4 _13333 = uint4((_89.read(uint2(int2(spvSMod(_12635, _13319), _12635 / _13319)), 0) * 255.0) + float4(0.5));
                    int _12639 = in.m_479 + 29;
                    int2 _13365 = int2(_89.get_width(), _89.get_height());
                    int _13366 = _13365.x;
                    uint4 _13380 = uint4((_89.read(uint2(int2(spvSMod(_12639, _13366), _12639 / _13366)), 0) * 255.0) + float4(0.5));
                    int _12645 = in.m_479 + 30;
                    int2 _13412 = int2(_89.get_width(), _89.get_height());
                    int _13413 = _13412.x;
                    uint4 _13427 = uint4((_89.read(uint2(int2(spvSMod(_12645, _13413), _12645 / _13413)), 0) * 255.0) + float4(0.5));
                    int _12652 = in.m_479 + 31;
                    int2 _13459 = int2(_89.get_width(), _89.get_height());
                    int _13460 = _13459.x;
                    uint4 _13474 = uint4((_89.read(uint2(int2(spvSMod(_12652, _13460), _12652 / _13460)), 0) * 255.0) + float4(0.5));
                    int _12659 = in.m_479 + 32;
                    int2 _13506 = int2(_89.get_width(), _89.get_height());
                    int _13507 = _13506.x;
                    uint4 _13521 = uint4((_89.read(uint2(int2(spvSMod(_12659, _13507), _12659 / _13507)), 0) * 255.0) + float4(0.5));
                    int _12665 = in.m_479 + 33;
                    int2 _13553 = int2(_89.get_width(), _89.get_height());
                    int _13554 = _13553.x;
                    uint4 _13568 = uint4((_89.read(uint2(int2(spvSMod(_12665, _13554), _12665 / _13554)), 0) * 255.0) + float4(0.5));
                    int _12669 = in.m_479 + 34;
                    int2 _13600 = int2(_89.get_width(), _89.get_height());
                    int _13601 = _13600.x;
                    uint4 _13615 = uint4((_89.read(uint2(int2(spvSMod(_12669, _13601), _12669 / _13601)), 0) * 255.0) + float4(0.5));
                    int _12675 = in.m_479 + 35;
                    int2 _13647 = int2(_89.get_width(), _89.get_height());
                    int _13648 = _13647.x;
                    uint4 _13662 = uint4((_89.read(uint2(int2(spvSMod(_12675, _13648), _12675 / _13648)), 0) * 255.0) + float4(0.5));
                    int _12682 = in.m_479 + 36;
                    int2 _13694 = int2(_89.get_width(), _89.get_height());
                    int _13695 = _13694.x;
                    uint4 _13709 = uint4((_89.read(uint2(int2(spvSMod(_12682, _13695), _12682 / _13695)), 0) * 255.0) + float4(0.5));
                    int _12689 = in.m_479 + 37;
                    int2 _13741 = int2(_89.get_width(), _89.get_height());
                    int _13742 = _13741.x;
                    uint4 _13756 = uint4((_89.read(uint2(int2(spvSMod(_12689, _13742), _12689 / _13742)), 0) * 255.0) + float4(0.5));
                    int _12695 = in.m_479 + 38;
                    int2 _13788 = int2(_89.get_width(), _89.get_height());
                    int _13789 = _13788.x;
                    uint4 _13803 = uint4((_89.read(uint2(int2(spvSMod(_12695, _13789), _12695 / _13789)), 0) * 255.0) + float4(0.5));
                    float4 _12702 = float4(((((as_type<float>(((_12910.x | (_12910.y << 8u)) | (_12910.z << 16u)) | (_12910.w << 24u)) * _21477.x) + (as_type<float>(((_12957.x | (_12957.y << 8u)) | (_12957.z << 16u)) | (_12957.w << 24u)) * _21477.y)) + (as_type<float>(((_13004.x | (_13004.y << 8u)) | (_13004.z << 16u)) | (_13004.w << 24u)) * _21477.z)) + (as_type<float>(((_13051.x | (_13051.y << 8u)) | (_13051.z << 16u)) | (_13051.w << 24u)) * _12564)) + as_type<float>(((_13098.x | (_13098.y << 8u)) | (_13098.z << 16u)) | (_13098.w << 24u)), ((((as_type<float>(((_13145.x | (_13145.y << 8u)) | (_13145.z << 16u)) | (_13145.w << 24u)) * _21477.x) + (as_type<float>(((_13192.x | (_13192.y << 8u)) | (_13192.z << 16u)) | (_13192.w << 24u)) * _21477.y)) + (as_type<float>(((_13239.x | (_13239.y << 8u)) | (_13239.z << 16u)) | (_13239.w << 24u)) * _21477.z)) + (as_type<float>(((_13286.x | (_13286.y << 8u)) | (_13286.z << 16u)) | (_13286.w << 24u)) * _12564)) + as_type<float>(((_13333.x | (_13333.y << 8u)) | (_13333.z << 16u)) | (_13333.w << 24u)), ((((as_type<float>(((_13380.x | (_13380.y << 8u)) | (_13380.z << 16u)) | (_13380.w << 24u)) * _21477.x) + (as_type<float>(((_13427.x | (_13427.y << 8u)) | (_13427.z << 16u)) | (_13427.w << 24u)) * _21477.y)) + (as_type<float>(((_13474.x | (_13474.y << 8u)) | (_13474.z << 16u)) | (_13474.w << 24u)) * _21477.z)) + (as_type<float>(((_13521.x | (_13521.y << 8u)) | (_13521.z << 16u)) | (_13521.w << 24u)) * _12564)) + as_type<float>(((_13568.x | (_13568.y << 8u)) | (_13568.z << 16u)) | (_13568.w << 24u)), ((((as_type<float>(((_13615.x | (_13615.y << 8u)) | (_13615.z << 16u)) | (_13615.w << 24u)) * _21477.x) + (as_type<float>(((_13662.x | (_13662.y << 8u)) | (_13662.z << 16u)) | (_13662.w << 24u)) * _21477.y)) + (as_type<float>(((_13709.x | (_13709.y << 8u)) | (_13709.z << 16u)) | (_13709.w << 24u)) * _21477.z)) + (as_type<float>(((_13756.x | (_13756.y << 8u)) | (_13756.z << 16u)) | (_13756.w << 24u)) * _12564)) + as_type<float>(((_13803.x | (_13803.y << 8u)) | (_13803.z << 16u)) | (_13803.w << 24u)));
                    float4 _12705 = fast::clamp(_12702, float4(0.0), float4(1.0));
                    float _12709 = _12705.w;
                    _21478 = float4(_12705.xyz * _12709, _12709);
                    break;
                } while(false);
                _21479 = _21478;
            }
            else
            {
                _21479 = _978.sample(_978Smplr, mix(_12264.xy, _12264.zw, _1551 / _1610));
            }
            float4 _21496;
            if (_1523)
            {
                _21496 = _21476 * _21479;
            }
            else
            {
                if (!_1525)
                {
                    int _1660 = in.m_479 + 3;
                    int2 _13840 = int2(_89.get_width(), _89.get_height());
                    int _13841 = _13840.x;
                    uint4 _13855 = uint4((_89.read(uint2(int2(spvSMod(_1660, _13841), _1660 / _13841)), 0) * 255.0) + float4(0.5));
                    float _1664 = as_type<float>(((_13855.x | (_13855.y << 8u)) | (_13855.z << 16u)) | (_13855.w << 24u)) * _1582;
                    out.m_1291 = float4((_21476.xyz * _21479.xyz) * _1664, (_21476.w * _21479.w) * _1664);
                    break;
                }
                float4 _20776 = _21476;
                _20776.w = _21476.w * _21479.w;
                _21496 = _20776;
            }
            int _1689 = in.m_479 + 3;
            int2 _13887 = int2(_89.get_width(), _89.get_height());
            int _13888 = _13887.x;
            uint4 _13902 = uint4((_89.read(uint2(int2(spvSMod(_1689, _13888), _1689 / _13888)), 0) * 255.0) + float4(0.5));
            out.m_1291 = float4(_21496.xyz, (_21496.w * as_type<float>(((_13902.x | (_13902.y << 8u)) | (_13902.z << 16u)) | (_13902.w << 24u))) * _1582);
            break;
        }
        float _21246;
        _21246 = 0.0;
        bool _21308;
        float _21698;
        bool _21311;
        for (int _21245 = 0; _21245 < 4; _21311 = _21308, _21246 = _21698, _21245++)
        {
            float2 _1722 = in.m_308 + ((float2(float(_21245 & 1), float(_21245 >> 1)) * 0.5) - float2(0.25));
            bool _21337;
            do
            {
                do
                {
                    int _14117 = in.m_479 + 1;
                    int2 _14266 = int2(_89.get_width(), _89.get_height());
                    int _14267 = _14266.x;
                    uint4 _14281 = uint4((_89.read(uint2(int2(spvSMod(_14117, _14267), _14117 / _14267)), 0) * 255.0) + float4(0.5));
                    int _14119 = int(((_14281.x | (_14281.y << 8u)) | (_14281.z << 16u)) | (_14281.w << 24u));
                    bool _21298;
                    bool _21309;
                    int _21282 = _14119;
                    for (;;)
                    {
                        if (_21282 != 0)
                        {
                            int _14126 = _21282 + 2;
                            int2 _14344 = int2(_89.get_width(), _89.get_height());
                            int _14345 = _14344.x;
                            uint4 _14359 = uint4((_89.read(uint2(int2(spvSMod(_14126, _14345), _14126 / _14345)), 0) * 255.0) + float4(0.5));
                            int _14310 = _21282 + 3;
                            int2 _14391 = int2(_89.get_width(), _89.get_height());
                            int _14392 = _14391.x;
                            uint4 _14406 = uint4((_89.read(uint2(int2(spvSMod(_14310, _14392), _14310 / _14392)), 0) * 255.0) + float4(0.5));
                            int _14293 = _21282 + 4;
                            int2 _14448 = int2(_89.get_width(), _89.get_height());
                            int _14449 = _14448.x;
                            uint4 _14463 = uint4((_89.read(uint2(int2(spvSMod(_14293, _14449), _14293 / _14449)), 0) * 255.0) + float4(0.5));
                            int _14414 = _21282 + 5;
                            int2 _14495 = int2(_89.get_width(), _89.get_height());
                            int _14496 = _14495.x;
                            uint4 _14510 = uint4((_89.read(uint2(int2(spvSMod(_14414, _14496), _14414 / _14496)), 0) * 255.0) + float4(0.5));
                            int _14300 = _21282 + 6;
                            int2 _14552 = int2(_89.get_width(), _89.get_height());
                            int _14553 = _14552.x;
                            uint4 _14567 = uint4((_89.read(uint2(int2(spvSMod(_14300, _14553), _14300 / _14553)), 0) * 255.0) + float4(0.5));
                            int _14518 = _21282 + 7;
                            int2 _14599 = int2(_89.get_width(), _89.get_height());
                            int _14600 = _14599.x;
                            uint4 _14614 = uint4((_89.read(uint2(int2(spvSMod(_14518, _14600), _14518 / _14600)), 0) * 255.0) + float4(0.5));
                            float2 _14302 = ((float2(as_type<float>(((_14359.x | (_14359.y << 8u)) | (_14359.z << 16u)) | (_14359.w << 24u)), as_type<float>(((_14406.x | (_14406.y << 8u)) | (_14406.z << 16u)) | (_14406.w << 24u))) * _1722.x) + (float2(as_type<float>(((_14463.x | (_14463.y << 8u)) | (_14463.z << 16u)) | (_14463.w << 24u)), as_type<float>(((_14510.x | (_14510.y << 8u)) | (_14510.z << 16u)) | (_14510.w << 24u))) * _1722.y)) + float2(as_type<float>(((_14567.x | (_14567.y << 8u)) | (_14567.z << 16u)) | (_14567.w << 24u)), as_type<float>(((_14614.x | (_14614.y << 8u)) | (_14614.z << 16u)) | (_14614.w << 24u)));
                            int _14130 = _21282 + 1;
                            int2 _14640 = int2(_89.get_width(), _89.get_height());
                            int _14641 = _14640.x;
                            uint4 _14655 = uint4((_89.read(uint2(int2(spvSMod(_14130, _14641), _14130 / _14641)), 0) * 255.0) + float4(0.5));
                            if (int(((_14655.x | (_14655.y << 8u)) | (_14655.z << 16u)) | (_14655.w << 24u)) == 1)
                            {
                                int _14136 = _21282 + 9;
                                int2 _14681 = int2(_89.get_width(), _89.get_height());
                                int _14682 = _14681.x;
                                uint4 _14696 = uint4((_89.read(uint2(int2(spvSMod(_14136, _14682), _14136 / _14682)), 0) * 255.0) + float4(0.5));
                                int _14138 = int(((_14696.x | (_14696.y << 8u)) | (_14696.z << 16u)) | (_14696.w << 24u));
                                int _14140 = _21282 + 10;
                                int _21289;
                                _21289 = 0;
                                int _21701;
                                for (int _21287 = _14140; _21287 < (_14140 + (_14138 * 4)); _21289 = _21701, _21287 += 4)
                                {
                                    int2 _14752 = int2(_89.get_width(), _89.get_height());
                                    int _14753 = _14752.x;
                                    uint4 _14767 = uint4((_89.read(uint2(int2(spvSMod(_21287, _14753), _21287 / _14753)), 0) * 255.0) + float4(0.5));
                                    float _14726 = as_type<float>(((_14767.x | (_14767.y << 8u)) | (_14767.z << 16u)) | (_14767.w << 24u));
                                    int _14718 = _21287 + 1;
                                    int2 _14799 = int2(_89.get_width(), _89.get_height());
                                    int _14800 = _14799.x;
                                    uint4 _14814 = uint4((_89.read(uint2(int2(spvSMod(_14718, _14800), _14718 / _14800)), 0) * 255.0) + float4(0.5));
                                    float _14773 = as_type<float>(((_14814.x | (_14814.y << 8u)) | (_14814.z << 16u)) | (_14814.w << 24u));
                                    int _14704 = _21287 + 2;
                                    int2 _14856 = int2(_89.get_width(), _89.get_height());
                                    int _14857 = _14856.x;
                                    uint4 _14871 = uint4((_89.read(uint2(int2(spvSMod(_14704, _14857), _14704 / _14857)), 0) * 255.0) + float4(0.5));
                                    int _14822 = _21287 + 3;
                                    int2 _14903 = int2(_89.get_width(), _89.get_height());
                                    int _14904 = _14903.x;
                                    uint4 _14918 = uint4((_89.read(uint2(int2(spvSMod(_14822, _14904), _14822 / _14904)), 0) * 255.0) + float4(0.5));
                                    float _14877 = as_type<float>(((_14918.x | (_14918.y << 8u)) | (_14918.z << 16u)) | (_14918.w << 24u));
                                    bool _14163 = (_14773 <= _14302.y) != (_14877 <= _14302.y);
                                    bool _14189;
                                    if (_14163)
                                    {
                                        _14189 = (_14726 + (((_14302.y - _14773) * (as_type<float>(((_14871.x | (_14871.y << 8u)) | (_14871.z << 16u)) | (_14871.w << 24u)) - _14726)) / (_14877 - _14773))) > _14302.x;
                                    }
                                    else
                                    {
                                        _14189 = _14163;
                                    }
                                    if (_14189)
                                    {
                                        _21701 = _21289 + ((_14877 > _14773) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _21701 = _21289;
                                    }
                                }
                                int _14205 = _21282 + 8;
                                int2 _14944 = int2(_89.get_width(), _89.get_height());
                                int _14945 = _14944.x;
                                uint4 _14959 = uint4((_89.read(uint2(int2(spvSMod(_14205, _14945), _14205 / _14945)), 0) * 255.0) + float4(0.5));
                                bool _21290;
                                if ((((_14959.x | (_14959.y << 8u)) | (_14959.z << 16u)) | (_14959.w << 24u)) == 0u)
                                {
                                    _21290 = _21289 == 0;
                                }
                                else
                                {
                                    _21290 = (_21289 & 1) == 0;
                                }
                                if (_21290)
                                {
                                    _21309 = false;
                                    _21298 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _14221 = _21282 + 8;
                                int2 _15015 = int2(_89.get_width(), _89.get_height());
                                int _15016 = _15015.x;
                                uint4 _15030 = uint4((_89.read(uint2(int2(spvSMod(_14221, _15016), _14221 / _15016)), 0) * 255.0) + float4(0.5));
                                int _14981 = _21282 + 9;
                                int2 _15062 = int2(_89.get_width(), _89.get_height());
                                int _15063 = _15062.x;
                                uint4 _15077 = uint4((_89.read(uint2(int2(spvSMod(_14981, _15063), _14981 / _15063)), 0) * 255.0) + float4(0.5));
                                int _14967 = _21282 + 10;
                                int2 _15119 = int2(_89.get_width(), _89.get_height());
                                int _15120 = _15119.x;
                                uint4 _15134 = uint4((_89.read(uint2(int2(spvSMod(_14967, _15120), _14967 / _15120)), 0) * 255.0) + float4(0.5));
                                int _15085 = _21282 + 11;
                                int2 _15166 = int2(_89.get_width(), _89.get_height());
                                int _15167 = _15166.x;
                                uint4 _15181 = uint4((_89.read(uint2(int2(spvSMod(_15085, _15167), _15085 / _15167)), 0) * 255.0) + float4(0.5));
                                float4 _14973 = float4(as_type<float>(((_15030.x | (_15030.y << 8u)) | (_15030.z << 16u)) | (_15030.w << 24u)), as_type<float>(((_15077.x | (_15077.y << 8u)) | (_15077.z << 16u)) | (_15077.w << 24u)), as_type<float>(((_15134.x | (_15134.y << 8u)) | (_15134.z << 16u)) | (_15134.w << 24u)), as_type<float>(((_15181.x | (_15181.y << 8u)) | (_15181.z << 16u)) | (_15181.w << 24u)));
                                int _14224 = _21282 + 12;
                                int2 _15237 = int2(_89.get_width(), _89.get_height());
                                int _15238 = _15237.x;
                                uint4 _15252 = uint4((_89.read(uint2(int2(spvSMod(_14224, _15238), _14224 / _15238)), 0) * 255.0) + float4(0.5));
                                int _15203 = _21282 + 13;
                                int2 _15284 = int2(_89.get_width(), _89.get_height());
                                int _15285 = _15284.x;
                                uint4 _15299 = uint4((_89.read(uint2(int2(spvSMod(_15203, _15285), _15203 / _15285)), 0) * 255.0) + float4(0.5));
                                int _15189 = _21282 + 14;
                                int2 _15341 = int2(_89.get_width(), _89.get_height());
                                int _15342 = _15341.x;
                                uint4 _15356 = uint4((_89.read(uint2(int2(spvSMod(_15189, _15342), _15189 / _15342)), 0) * 255.0) + float4(0.5));
                                int _15307 = _21282 + 15;
                                int2 _15388 = int2(_89.get_width(), _89.get_height());
                                int _15389 = _15388.x;
                                uint4 _15403 = uint4((_89.read(uint2(int2(spvSMod(_15307, _15389), _15307 / _15389)), 0) * 255.0) + float4(0.5));
                                bool _21286;
                                do
                                {
                                    bool _15420 = any(_14302 < _14973.xy);
                                    bool _15429;
                                    if (!_15420)
                                    {
                                        _15429 = any(_14302 >= _14973.zw);
                                    }
                                    else
                                    {
                                        _15429 = _15420;
                                    }
                                    if (_15429)
                                    {
                                        _21286 = false;
                                        break;
                                    }
                                    float2 _15437 = (_14973.zw - _14973.xy) * 0.5;
                                    float2 _15443 = _14302 - (_14973.xy + _15437);
                                    float _21285;
                                    if (_15443.y < 0.0)
                                    {
                                        _21285 = (_15443.x < 0.0) ? as_type<float>(((_15252.x | (_15252.y << 8u)) | (_15252.z << 16u)) | (_15252.w << 24u)) : as_type<float>(((_15299.x | (_15299.y << 8u)) | (_15299.z << 16u)) | (_15299.w << 24u));
                                    }
                                    else
                                    {
                                        _21285 = (_15443.x < 0.0) ? as_type<float>(((_15403.x | (_15403.y << 8u)) | (_15403.z << 16u)) | (_15403.w << 24u)) : as_type<float>(((_15356.x | (_15356.y << 8u)) | (_15356.z << 16u)) | (_15356.w << 24u));
                                    }
                                    float2 _15481 = fast::max((abs(_15443) - _15437) + float2(_21285), float2(0.0));
                                    _21286 = dot(_15481, _15481) <= (_21285 * _21285);
                                    break;
                                } while(false);
                                if (!_21286)
                                {
                                    _21309 = false;
                                    _21298 = true;
                                    break;
                                }
                            }
                            int2 _15516 = int2(_89.get_width(), _89.get_height());
                            int _15517 = _15516.x;
                            uint4 _15531 = uint4((_89.read(uint2(int2(spvSMod(_21282, _15517), _21282 / _15517)), 0) * 255.0) + float4(0.5));
                            _21282 = int(((_15531.x | (_15531.y << 8u)) | (_15531.z << 16u)) | (_15531.w << 24u));
                            continue;
                        }
                        else
                        {
                            _21309 = _21311;
                            _21298 = false;
                            break;
                        }
                    }
                    if (_21298)
                    {
                        _21308 = _21309;
                        break;
                    }
                    _21308 = true;
                    break;
                } while(false);
                if (!_21308)
                {
                    _21337 = false;
                    break;
                }
                int _13938 = in.m_479 + 4;
                int2 _15594 = int2(_89.get_width(), _89.get_height());
                int _15595 = _15594.x;
                uint4 _15609 = uint4((_89.read(uint2(int2(spvSMod(_13938, _15595), _13938 / _15595)), 0) * 255.0) + float4(0.5));
                int _15560 = in.m_479 + 5;
                int2 _15641 = int2(_89.get_width(), _89.get_height());
                int _15642 = _15641.x;
                uint4 _15656 = uint4((_89.read(uint2(int2(spvSMod(_15560, _15642), _15560 / _15642)), 0) * 255.0) + float4(0.5));
                int _15543 = in.m_479 + 6;
                int2 _15698 = int2(_89.get_width(), _89.get_height());
                int _15699 = _15698.x;
                uint4 _15713 = uint4((_89.read(uint2(int2(spvSMod(_15543, _15699), _15543 / _15699)), 0) * 255.0) + float4(0.5));
                int _15664 = in.m_479 + 7;
                int2 _15745 = int2(_89.get_width(), _89.get_height());
                int _15746 = _15745.x;
                uint4 _15760 = uint4((_89.read(uint2(int2(spvSMod(_15664, _15746), _15664 / _15746)), 0) * 255.0) + float4(0.5));
                int _15550 = in.m_479 + 8;
                int2 _15802 = int2(_89.get_width(), _89.get_height());
                int _15803 = _15802.x;
                uint4 _15817 = uint4((_89.read(uint2(int2(spvSMod(_15550, _15803), _15550 / _15803)), 0) * 255.0) + float4(0.5));
                int _15768 = in.m_479 + 9;
                int2 _15849 = int2(_89.get_width(), _89.get_height());
                int _15850 = _15849.x;
                uint4 _15864 = uint4((_89.read(uint2(int2(spvSMod(_15768, _15850), _15768 / _15850)), 0) * 255.0) + float4(0.5));
                float2 _15552 = ((float2(as_type<float>(((_15609.x | (_15609.y << 8u)) | (_15609.z << 16u)) | (_15609.w << 24u)), as_type<float>(((_15656.x | (_15656.y << 8u)) | (_15656.z << 16u)) | (_15656.w << 24u))) * _1722.x) + (float2(as_type<float>(((_15713.x | (_15713.y << 8u)) | (_15713.z << 16u)) | (_15713.w << 24u)), as_type<float>(((_15760.x | (_15760.y << 8u)) | (_15760.z << 16u)) | (_15760.w << 24u))) * _1722.y)) + float2(as_type<float>(((_15817.x | (_15817.y << 8u)) | (_15817.z << 16u)) | (_15817.w << 24u)), as_type<float>(((_15864.x | (_15864.y << 8u)) | (_15864.z << 16u)) | (_15864.w << 24u)));
                int2 _15920 = int2(_89.get_width(), _89.get_height());
                int _15921 = _15920.x;
                uint4 _15935 = uint4((_89.read(uint2(int2(spvSMod(_1297, _15921), _1297 / _15921)), 0) * 255.0) + float4(0.5));
                int _15886 = in.m_479 + 11;
                int2 _15967 = int2(_89.get_width(), _89.get_height());
                int _15968 = _15967.x;
                uint4 _15982 = uint4((_89.read(uint2(int2(spvSMod(_15886, _15968), _15886 / _15968)), 0) * 255.0) + float4(0.5));
                int _15872 = in.m_479 + 12;
                int2 _16024 = int2(_89.get_width(), _89.get_height());
                int _16025 = _16024.x;
                uint4 _16039 = uint4((_89.read(uint2(int2(spvSMod(_15872, _16025), _15872 / _16025)), 0) * 255.0) + float4(0.5));
                int _15990 = in.m_479 + 13;
                int2 _16071 = int2(_89.get_width(), _89.get_height());
                int _16072 = _16071.x;
                uint4 _16086 = uint4((_89.read(uint2(int2(spvSMod(_15990, _16072), _15990 / _16072)), 0) * 255.0) + float4(0.5));
                float4 _15878 = float4(as_type<float>(((_15935.x | (_15935.y << 8u)) | (_15935.z << 16u)) | (_15935.w << 24u)), as_type<float>(((_15982.x | (_15982.y << 8u)) | (_15982.z << 16u)) | (_15982.w << 24u)), as_type<float>(((_16039.x | (_16039.y << 8u)) | (_16039.z << 16u)) | (_16039.w << 24u)), as_type<float>(((_16086.x | (_16086.y << 8u)) | (_16086.z << 16u)) | (_16086.w << 24u)));
                if (_1202 == 3)
                {
                    int _13947 = in.m_479 + 16;
                    int _13949 = in.m_479 + 14;
                    int2 _16112 = int2(_89.get_width(), _89.get_height());
                    int _16113 = _16112.x;
                    uint4 _16127 = uint4((_89.read(uint2(int2(spvSMod(_13949, _16113), _13949 / _16113)), 0) * 255.0) + float4(0.5));
                    int _13953 = _13947 + (int(((_16127.x | (_16127.y << 8u)) | (_16127.z << 16u)) | (_16127.w << 24u)) * 4);
                    int _21332;
                    _21332 = 0;
                    int _21723;
                    for (int _21331 = _13947; _21331 < _13953; _21332 = _21723, _21331 += 4)
                    {
                        int2 _16183 = int2(_89.get_width(), _89.get_height());
                        int _16184 = _16183.x;
                        uint4 _16198 = uint4((_89.read(uint2(int2(spvSMod(_21331, _16184), _21331 / _16184)), 0) * 255.0) + float4(0.5));
                        float _16157 = as_type<float>(((_16198.x | (_16198.y << 8u)) | (_16198.z << 16u)) | (_16198.w << 24u));
                        int _16149 = _21331 + 1;
                        int2 _16230 = int2(_89.get_width(), _89.get_height());
                        int _16231 = _16230.x;
                        uint4 _16245 = uint4((_89.read(uint2(int2(spvSMod(_16149, _16231), _16149 / _16231)), 0) * 255.0) + float4(0.5));
                        float _16204 = as_type<float>(((_16245.x | (_16245.y << 8u)) | (_16245.z << 16u)) | (_16245.w << 24u));
                        int _16135 = _21331 + 2;
                        int2 _16287 = int2(_89.get_width(), _89.get_height());
                        int _16288 = _16287.x;
                        uint4 _16302 = uint4((_89.read(uint2(int2(spvSMod(_16135, _16288), _16135 / _16288)), 0) * 255.0) + float4(0.5));
                        int _16253 = _21331 + 3;
                        int2 _16334 = int2(_89.get_width(), _89.get_height());
                        int _16335 = _16334.x;
                        uint4 _16349 = uint4((_89.read(uint2(int2(spvSMod(_16253, _16335), _16253 / _16335)), 0) * 255.0) + float4(0.5));
                        float _16308 = as_type<float>(((_16349.x | (_16349.y << 8u)) | (_16349.z << 16u)) | (_16349.w << 24u));
                        bool _13974 = (_16204 <= _15552.y) != (_16308 <= _15552.y);
                        bool _14000;
                        if (_13974)
                        {
                            _14000 = (_16157 + (((_15552.y - _16204) * (as_type<float>(((_16302.x | (_16302.y << 8u)) | (_16302.z << 16u)) | (_16302.w << 24u)) - _16157)) / (_16308 - _16204))) > _15552.x;
                        }
                        else
                        {
                            _14000 = _13974;
                        }
                        if (_14000)
                        {
                            _21723 = _21332 + ((_16308 > _16204) ? 1 : (-1));
                        }
                        else
                        {
                            _21723 = _21332;
                        }
                    }
                    int _14016 = in.m_479 + 15;
                    int2 _16375 = int2(_89.get_width(), _89.get_height());
                    int _16376 = _16375.x;
                    uint4 _16390 = uint4((_89.read(uint2(int2(spvSMod(_14016, _16376), _14016 / _16376)), 0) * 255.0) + float4(0.5));
                    bool _21333;
                    if ((((_16390.x | (_16390.y << 8u)) | (_16390.z << 16u)) | (_16390.w << 24u)) == 0u)
                    {
                        _21333 = _21332 != 0;
                    }
                    else
                    {
                        _21333 = (_21332 & 1) != 0;
                    }
                    _21337 = _21333;
                    break;
                }
                if (_1529 || _1204)
                {
                    bool _14045 = all(_15552 >= _15878.xy);
                    bool _14053;
                    if (_14045)
                    {
                        _14053 = all(_15552 < _15878.zw);
                    }
                    else
                    {
                        _14053 = _14045;
                    }
                    _21337 = _14053;
                    break;
                }
                int _14056 = in.m_479 + 14;
                int2 _16446 = int2(_89.get_width(), _89.get_height());
                int _16447 = _16446.x;
                uint4 _16461 = uint4((_89.read(uint2(int2(spvSMod(_14056, _16447), _14056 / _16447)), 0) * 255.0) + float4(0.5));
                float _16420 = as_type<float>(((_16461.x | (_16461.y << 8u)) | (_16461.z << 16u)) | (_16461.w << 24u));
                int _16412 = in.m_479 + 15;
                int2 _16493 = int2(_89.get_width(), _89.get_height());
                int _16494 = _16493.x;
                uint4 _16508 = uint4((_89.read(uint2(int2(spvSMod(_16412, _16494), _16412 / _16494)), 0) * 255.0) + float4(0.5));
                float _16467 = as_type<float>(((_16508.x | (_16508.y << 8u)) | (_16508.z << 16u)) | (_16508.w << 24u));
                int _16398 = in.m_479 + 16;
                int2 _16550 = int2(_89.get_width(), _89.get_height());
                int _16551 = _16550.x;
                uint4 _16565 = uint4((_89.read(uint2(int2(spvSMod(_16398, _16551), _16398 / _16551)), 0) * 255.0) + float4(0.5));
                float _16524 = as_type<float>(((_16565.x | (_16565.y << 8u)) | (_16565.z << 16u)) | (_16565.w << 24u));
                int _16516 = in.m_479 + 17;
                int2 _16597 = int2(_89.get_width(), _89.get_height());
                int _16598 = _16597.x;
                uint4 _16612 = uint4((_89.read(uint2(int2(spvSMod(_16516, _16598), _16516 / _16598)), 0) * 255.0) + float4(0.5));
                float _16571 = as_type<float>(((_16612.x | (_16612.y << 8u)) | (_16612.z << 16u)) | (_16612.w << 24u));
                bool _21326;
                do
                {
                    bool _16629 = any(_15552 < _15878.xy);
                    bool _16638;
                    if (!_16629)
                    {
                        _16638 = any(_15552 >= _15878.zw);
                    }
                    else
                    {
                        _16638 = _16629;
                    }
                    if (_16638)
                    {
                        _21326 = false;
                        break;
                    }
                    float2 _16646 = (_15878.zw - _15878.xy) * 0.5;
                    float2 _16652 = _15552 - (_15878.xy + _16646);
                    float _21325;
                    if (_16652.y < 0.0)
                    {
                        _21325 = (_16652.x < 0.0) ? _16420 : _16467;
                    }
                    else
                    {
                        _21325 = (_16652.x < 0.0) ? _16571 : _16524;
                    }
                    float2 _16690 = fast::max((abs(_16652) - _16646) + float2(_21325), float2(0.0));
                    _21326 = dot(_16690, _16690) <= (_21325 * _21325);
                    break;
                } while(false);
                if (!_21326)
                {
                    _21337 = false;
                    break;
                }
                if (_1202 != 2)
                {
                    _21337 = true;
                    break;
                }
                int _14070 = in.m_479 + 18;
                int2 _16731 = int2(_89.get_width(), _89.get_height());
                int _16732 = _16731.x;
                uint4 _16746 = uint4((_89.read(uint2(int2(spvSMod(_14070, _16732), _14070 / _16732)), 0) * 255.0) + float4(0.5));
                float _16705 = as_type<float>(((_16746.x | (_16746.y << 8u)) | (_16746.z << 16u)) | (_16746.w << 24u));
                float _14075 = -_16705;
                float4 _14079 = _15878 + float4(_16705, _16705, _14075, _14075);
                float4 _14085 = fast::max(float4(_16420, _16467, _16524, _16571) - float4(_16705), float4(0.0));
                bool _21330;
                do
                {
                    float2 _16761 = _14079.xy;
                    bool _16763 = any(_15552 < _16761);
                    bool _16772;
                    if (!_16763)
                    {
                        _16772 = any(_15552 >= _14079.zw);
                    }
                    else
                    {
                        _16772 = _16763;
                    }
                    if (_16772)
                    {
                        _21330 = false;
                        break;
                    }
                    float2 _16780 = (_14079.zw - _16761) * 0.5;
                    float2 _16786 = _15552 - (_16761 + _16780);
                    float _21329;
                    if (_16786.y < 0.0)
                    {
                        float _21328;
                        if (_16786.x < 0.0)
                        {
                            _21328 = _14085.x;
                        }
                        else
                        {
                            _21328 = _14085.y;
                        }
                        _21329 = _21328;
                    }
                    else
                    {
                        float _21327;
                        if (_16786.x < 0.0)
                        {
                            _21327 = _14085.w;
                        }
                        else
                        {
                            _21327 = _14085.z;
                        }
                        _21329 = _21327;
                    }
                    float2 _16824 = fast::max((abs(_16786) - _16780) + float2(_21329), float2(0.0));
                    _21330 = dot(_16824, _16824) <= (_21329 * _21329);
                    break;
                } while(false);
                _21337 = !_21330;
                break;
            } while(false);
            if (_21337)
            {
                _21698 = _21246 + 0.25;
            }
            else
            {
                _21698 = _21246;
            }
        }
        if (_21246 == 0.0)
        {
            discard_fragment();
        }
        int _1742 = in.m_479 + 2;
        int2 _16859 = int2(_89.get_width(), _89.get_height());
        int _16860 = _16859.x;
        uint4 _16874 = uint4((_89.read(uint2(int2(spvSMod(_1742, _16860), _1742 / _16860)), 0) * 255.0) + float4(0.5));
        int _1745 = int(((_16874.x | (_16874.y << 8u)) | (_16874.z << 16u)) | (_16874.w << 24u));
        float4 _21258;
        do
        {
            int2 _17076 = int2(_89.get_width(), _89.get_height());
            int _17077 = _17076.x;
            uint4 _17091 = uint4((_89.read(uint2(int2(spvSMod(_1745, _17077), _1745 / _17077)), 0) * 255.0) + float4(0.5));
            int _16906 = int(((_17091.x | (_17091.y << 8u)) | (_17091.z << 16u)) | (_17091.w << 24u));
            if (_16906 == 0)
            {
                int _16911 = _1745 + 1;
                int2 _17105 = int2(_89.get_width(), _89.get_height());
                int _17106 = _17105.x;
                _21258 = float4(uint4((_89.read(uint2(int2(spvSMod(_16911, _17106), _16911 / _17106)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _16916 = _1745 + 1;
            int2 _17162 = int2(_89.get_width(), _89.get_height());
            int _17163 = _17162.x;
            uint4 _17177 = uint4((_89.read(uint2(int2(spvSMod(_16916, _17163), _16916 / _17163)), 0) * 255.0) + float4(0.5));
            int _17128 = _1745 + 2;
            int2 _17209 = int2(_89.get_width(), _89.get_height());
            int _17210 = _17209.x;
            uint4 _17224 = uint4((_89.read(uint2(int2(spvSMod(_17128, _17210), _17128 / _17210)), 0) * 255.0) + float4(0.5));
            float2 _16918 = in.m_308 - float2(as_type<float>(((_17177.x | (_17177.y << 8u)) | (_17177.z << 16u)) | (_17177.w << 24u)), as_type<float>(((_17224.x | (_17224.y << 8u)) | (_17224.z << 16u)) | (_17224.w << 24u)));
            int _16920 = _1745 + 3;
            int2 _17266 = int2(_89.get_width(), _89.get_height());
            int _17267 = _17266.x;
            uint4 _17281 = uint4((_89.read(uint2(int2(spvSMod(_16920, _17267), _16920 / _17267)), 0) * 255.0) + float4(0.5));
            float _17240 = as_type<float>(((_17281.x | (_17281.y << 8u)) | (_17281.z << 16u)) | (_17281.w << 24u));
            int _17232 = _1745 + 4;
            int2 _17313 = int2(_89.get_width(), _89.get_height());
            int _17314 = _17313.x;
            uint4 _17328 = uint4((_89.read(uint2(int2(spvSMod(_17232, _17314), _17232 / _17314)), 0) * 255.0) + float4(0.5));
            float _21247;
            if (_16906 == 1)
            {
                _21247 = dot(_16918, float2(_17240, as_type<float>(((_17328.x | (_17328.y << 8u)) | (_17328.z << 16u)) | (_17328.w << 24u))));
            }
            else
            {
                float _21248;
                if (_16906 == 2)
                {
                    _21248 = length(_16918) * _17240;
                }
                else
                {
                    _21248 = fract(((precise::atan2(_16918.y, _16918.x) * 0.15915493667125701904296875) + 0.5) - _17240);
                }
                _21247 = _21248;
            }
            int _16952 = _1745 + 5;
            int2 _17354 = int2(_89.get_width(), _89.get_height());
            int _17355 = _17354.x;
            uint4 _17369 = uint4((_89.read(uint2(int2(spvSMod(_16952, _17355), _16952 / _17355)), 0) * 255.0) + float4(0.5));
            int _16954 = int(((_17369.x | (_17369.y << 8u)) | (_17369.z << 16u)) | (_17369.w << 24u));
            float _21249;
            if (_16954 == 1)
            {
                _21249 = fract(_21247);
            }
            else
            {
                _21249 = _21247;
            }
            float _21250;
            if (_16954 == 2)
            {
                _21250 = 1.0 - abs(mod(_21249, 2.0) - 1.0);
            }
            else
            {
                _21250 = _21249;
            }
            int _16971 = _1745 + 6;
            int2 _17395 = int2(_89.get_width(), _89.get_height());
            int _17396 = _17395.x;
            uint4 _17410 = uint4((_89.read(uint2(int2(spvSMod(_16971, _17396), _16971 / _17396)), 0) * 255.0) + float4(0.5));
            int _16973 = int(((_17410.x | (_17410.y << 8u)) | (_17410.z << 16u)) | (_17410.w << 24u));
            int _16975 = _1745 + 7;
            if (_16973 == 0)
            {
                _21258 = float4(0.0);
                break;
            }
            if ((_16973 == 1) || (_21250 <= 0.0))
            {
                int _16987 = _1745 + 8;
                int2 _17424 = int2(_89.get_width(), _89.get_height());
                int _17425 = _17424.x;
                _21258 = float4(uint4((_89.read(uint2(int2(spvSMod(_16987, _17425), _16987 / _17425)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_21250 >= 1.0)
            {
                int _16997 = (_16975 + (2 * _16973)) - 1;
                int2 _17453 = int2(_89.get_width(), _89.get_height());
                int _17454 = _17453.x;
                _21258 = float4(uint4((_89.read(uint2(int2(spvSMod(_16997, _17454), _16997 / _17454)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _21253;
            _21253 = _16975;
            int _21251 = 1;
            for (;;)
            {
                bool _17005 = _21251 < (_16973 - 1);
                bool _17013;
                if (_17005)
                {
                    int _17009 = _21253 + 2;
                    int2 _17500 = int2(_89.get_width(), _89.get_height());
                    int _17501 = _17500.x;
                    uint4 _17515 = uint4((_89.read(uint2(int2(spvSMod(_17009, _17501), _17009 / _17501)), 0) * 255.0) + float4(0.5));
                    _17013 = _21250 > as_type<float>(((_17515.x | (_17515.y << 8u)) | (_17515.z << 16u)) | (_17515.w << 24u));
                }
                else
                {
                    _17013 = _17005;
                }
                if (_17013)
                {
                    _21253 += 2;
                    _21251++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _17547 = int2(_89.get_width(), _89.get_height());
            int _17548 = _17547.x;
            uint4 _17562 = uint4((_89.read(uint2(int2(spvSMod(_21253, _17548), _21253 / _17548)), 0) * 255.0) + float4(0.5));
            float _17521 = as_type<float>(((_17562.x | (_17562.y << 8u)) | (_17562.z << 16u)) | (_17562.w << 24u));
            int _17024 = _21253 + 2;
            int2 _17594 = int2(_89.get_width(), _89.get_height());
            int _17595 = _17594.x;
            uint4 _17609 = uint4((_89.read(uint2(int2(spvSMod(_17024, _17595), _17024 / _17595)), 0) * 255.0) + float4(0.5));
            float _17568 = as_type<float>(((_17609.x | (_17609.y << 8u)) | (_17609.z << 16u)) | (_17609.w << 24u));
            int _17027 = _21253 + 1;
            int2 _17623 = int2(_89.get_width(), _89.get_height());
            int _17624 = _17623.x;
            int _17030 = _21253 + 3;
            int2 _17652 = int2(_89.get_width(), _89.get_height());
            int _17653 = _17652.x;
            float _21256;
            if (_17568 > _17521)
            {
                _21256 = fast::clamp((_21250 - _17521) / (_17568 - _17521), 0.0, 1.0);
            }
            else
            {
                _21256 = 0.0;
            }
            _21258 = mix(float4(uint4((_89.read(uint2(int2(spvSMod(_17027, _17624), _17027 / _17624)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_89.read(uint2(int2(spvSMod(_17030, _17653), _17030 / _17653)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_21256));
            break;
        } while(false);
        float4 _21278;
        if (_1529)
        {
            int2 _17723 = int2(_89.get_width(), _89.get_height());
            int _17724 = _17723.x;
            uint4 _17738 = uint4((_89.read(uint2(int2(spvSMod(_1297, _17724), _1297 / _17724)), 0) * 255.0) + float4(0.5));
            int _17689 = in.m_479 + 11;
            int2 _17770 = int2(_89.get_width(), _89.get_height());
            int _17771 = _17770.x;
            uint4 _17785 = uint4((_89.read(uint2(int2(spvSMod(_17689, _17771), _17689 / _17771)), 0) * 255.0) + float4(0.5));
            int _17675 = in.m_479 + 12;
            int2 _17827 = int2(_89.get_width(), _89.get_height());
            int _17828 = _17827.x;
            uint4 _17842 = uint4((_89.read(uint2(int2(spvSMod(_17675, _17828), _17675 / _17828)), 0) * 255.0) + float4(0.5));
            int _17793 = in.m_479 + 13;
            int2 _17874 = int2(_89.get_width(), _89.get_height());
            int _17875 = _17874.x;
            uint4 _17889 = uint4((_89.read(uint2(int2(spvSMod(_17793, _17875), _17793 / _17875)), 0) * 255.0) + float4(0.5));
            float4 _17681 = float4(as_type<float>(((_17738.x | (_17738.y << 8u)) | (_17738.z << 16u)) | (_17738.w << 24u)), as_type<float>(((_17785.x | (_17785.y << 8u)) | (_17785.z << 16u)) | (_17785.w << 24u)), as_type<float>(((_17842.x | (_17842.y << 8u)) | (_17842.z << 16u)) | (_17842.w << 24u)), as_type<float>(((_17889.x | (_17889.y << 8u)) | (_17889.z << 16u)) | (_17889.w << 24u)));
            int _1764 = in.m_479 + 14;
            int2 _17945 = int2(_89.get_width(), _89.get_height());
            int _17946 = _17945.x;
            uint4 _17960 = uint4((_89.read(uint2(int2(spvSMod(_1764, _17946), _1764 / _17946)), 0) * 255.0) + float4(0.5));
            int _17911 = in.m_479 + 15;
            int2 _17992 = int2(_89.get_width(), _89.get_height());
            int _17993 = _17992.x;
            uint4 _18007 = uint4((_89.read(uint2(int2(spvSMod(_17911, _17993), _17911 / _17993)), 0) * 255.0) + float4(0.5));
            int _17897 = in.m_479 + 16;
            int2 _18049 = int2(_89.get_width(), _89.get_height());
            int _18050 = _18049.x;
            uint4 _18064 = uint4((_89.read(uint2(int2(spvSMod(_17897, _18050), _17897 / _18050)), 0) * 255.0) + float4(0.5));
            int _18015 = in.m_479 + 17;
            int2 _18096 = int2(_89.get_width(), _89.get_height());
            int _18097 = _18096.x;
            uint4 _18111 = uint4((_89.read(uint2(int2(spvSMod(_18015, _18097), _18015 / _18097)), 0) * 255.0) + float4(0.5));
            float4 _17903 = float4(as_type<float>(((_17960.x | (_17960.y << 8u)) | (_17960.z << 16u)) | (_17960.w << 24u)), as_type<float>(((_18007.x | (_18007.y << 8u)) | (_18007.z << 16u)) | (_18007.w << 24u)), as_type<float>(((_18064.x | (_18064.y << 8u)) | (_18064.z << 16u)) | (_18064.w << 24u)), as_type<float>(((_18111.x | (_18111.y << 8u)) | (_18111.z << 16u)) | (_18111.w << 24u)));
            int _1769 = in.m_479 + 4;
            int2 _18174 = int2(_89.get_width(), _89.get_height());
            int _18175 = _18174.x;
            uint4 _18189 = uint4((_89.read(uint2(int2(spvSMod(_1769, _18175), _1769 / _18175)), 0) * 255.0) + float4(0.5));
            int _18140 = in.m_479 + 5;
            int2 _18221 = int2(_89.get_width(), _89.get_height());
            int _18222 = _18221.x;
            uint4 _18236 = uint4((_89.read(uint2(int2(spvSMod(_18140, _18222), _18140 / _18222)), 0) * 255.0) + float4(0.5));
            int _18123 = in.m_479 + 6;
            int2 _18278 = int2(_89.get_width(), _89.get_height());
            int _18279 = _18278.x;
            uint4 _18293 = uint4((_89.read(uint2(int2(spvSMod(_18123, _18279), _18123 / _18279)), 0) * 255.0) + float4(0.5));
            int _18244 = in.m_479 + 7;
            int2 _18325 = int2(_89.get_width(), _89.get_height());
            int _18326 = _18325.x;
            uint4 _18340 = uint4((_89.read(uint2(int2(spvSMod(_18244, _18326), _18244 / _18326)), 0) * 255.0) + float4(0.5));
            int _18130 = in.m_479 + 8;
            int2 _18382 = int2(_89.get_width(), _89.get_height());
            int _18383 = _18382.x;
            uint4 _18397 = uint4((_89.read(uint2(int2(spvSMod(_18130, _18383), _18130 / _18383)), 0) * 255.0) + float4(0.5));
            int _18348 = in.m_479 + 9;
            int2 _18429 = int2(_89.get_width(), _89.get_height());
            int _18430 = _18429.x;
            uint4 _18444 = uint4((_89.read(uint2(int2(spvSMod(_18348, _18430), _18348 / _18430)), 0) * 255.0) + float4(0.5));
            float2 _1778 = (((float2(as_type<float>(((_18189.x | (_18189.y << 8u)) | (_18189.z << 16u)) | (_18189.w << 24u)), as_type<float>(((_18236.x | (_18236.y << 8u)) | (_18236.z << 16u)) | (_18236.w << 24u))) * in.m_308.x) + (float2(as_type<float>(((_18293.x | (_18293.y << 8u)) | (_18293.z << 16u)) | (_18293.w << 24u)), as_type<float>(((_18340.x | (_18340.y << 8u)) | (_18340.z << 16u)) | (_18340.w << 24u))) * in.m_308.y)) + float2(as_type<float>(((_18397.x | (_18397.y << 8u)) | (_18397.z << 16u)) | (_18397.w << 24u)), as_type<float>(((_18444.x | (_18444.y << 8u)) | (_18444.z << 16u)) | (_18444.w << 24u)))) - _17681.xy;
            float2 _1783 = _17681.zw - _17681.xy;
            float4 _21261;
            if (_1528)
            {
                float4 _21260;
                do
                {
                    float2 _18491 = fast::max(_1783, float2(9.9999997473787516355514526367188e-05));
                    int _18499 = in.m_479 + 39;
                    int2 _18732 = int2(_89.get_width(), _89.get_height());
                    int _18733 = _18732.x;
                    uint4 _18747 = uint4((_89.read(uint2(int2(spvSMod(_18499, _18733), _18499 / _18733)), 0) * 255.0) + float4(0.5));
                    int _18698 = in.m_479 + 40;
                    int2 _18779 = int2(_89.get_width(), _89.get_height());
                    int _18780 = _18779.x;
                    uint4 _18794 = uint4((_89.read(uint2(int2(spvSMod(_18698, _18780), _18698 / _18780)), 0) * 255.0) + float4(0.5));
                    float2 _18506 = (_1778 / _18491) - (float2(as_type<float>(((_18747.x | (_18747.y << 8u)) | (_18747.z << 16u)) | (_18747.w << 24u)), as_type<float>(((_18794.x | (_18794.y << 8u)) | (_18794.z << 16u)) | (_18794.w << 24u))) / fast::max(_18491, float2(1.0)));
                    bool _18509 = any(_18506 < float2(0.0));
                    bool _18516;
                    if (!_18509)
                    {
                        _18516 = any(_18506 > float2(1.0));
                    }
                    else
                    {
                        _18516 = _18509;
                    }
                    if (_18516)
                    {
                        _21260 = float4(0.0);
                        break;
                    }
                    float4 _18526 = _978.sample(_978Smplr, mix(_17903.xy, _17903.zw, _18506));
                    int _18528 = in.m_479 + 18;
                    int2 _18820 = int2(_89.get_width(), _89.get_height());
                    int _18821 = _18820.x;
                    uint4 _18835 = uint4((_89.read(uint2(int2(spvSMod(_18528, _18821), _18528 / _18821)), 0) * 255.0) + float4(0.5));
                    if (int(((_18835.x | (_18835.y << 8u)) | (_18835.z << 16u)) | (_18835.w << 24u)) == 0)
                    {
                        _21260 = _18526;
                        break;
                    }
                    float _18536 = _18526.w;
                    float3 _21259;
                    if (_18536 > 9.9999997473787516355514526367188e-05)
                    {
                        _21259 = _18526.xyz / float3(_18536);
                    }
                    else
                    {
                        _21259 = float3(0.0);
                    }
                    int _18549 = in.m_479 + 19;
                    int2 _18867 = int2(_89.get_width(), _89.get_height());
                    int _18868 = _18867.x;
                    uint4 _18882 = uint4((_89.read(uint2(int2(spvSMod(_18549, _18868), _18549 / _18868)), 0) * 255.0) + float4(0.5));
                    int _18557 = in.m_479 + 20;
                    int2 _18914 = int2(_89.get_width(), _89.get_height());
                    int _18915 = _18914.x;
                    uint4 _18929 = uint4((_89.read(uint2(int2(spvSMod(_18557, _18915), _18557 / _18915)), 0) * 255.0) + float4(0.5));
                    int _18564 = in.m_479 + 21;
                    int2 _18961 = int2(_89.get_width(), _89.get_height());
                    int _18962 = _18961.x;
                    uint4 _18976 = uint4((_89.read(uint2(int2(spvSMod(_18564, _18962), _18564 / _18962)), 0) * 255.0) + float4(0.5));
                    int _18571 = in.m_479 + 22;
                    int2 _19008 = int2(_89.get_width(), _89.get_height());
                    int _19009 = _19008.x;
                    uint4 _19023 = uint4((_89.read(uint2(int2(spvSMod(_18571, _19009), _18571 / _19009)), 0) * 255.0) + float4(0.5));
                    int _18577 = in.m_479 + 23;
                    int2 _19055 = int2(_89.get_width(), _89.get_height());
                    int _19056 = _19055.x;
                    uint4 _19070 = uint4((_89.read(uint2(int2(spvSMod(_18577, _19056), _18577 / _19056)), 0) * 255.0) + float4(0.5));
                    int _18581 = in.m_479 + 24;
                    int2 _19102 = int2(_89.get_width(), _89.get_height());
                    int _19103 = _19102.x;
                    uint4 _19117 = uint4((_89.read(uint2(int2(spvSMod(_18581, _19103), _18581 / _19103)), 0) * 255.0) + float4(0.5));
                    int _18587 = in.m_479 + 25;
                    int2 _19149 = int2(_89.get_width(), _89.get_height());
                    int _19150 = _19149.x;
                    uint4 _19164 = uint4((_89.read(uint2(int2(spvSMod(_18587, _19150), _18587 / _19150)), 0) * 255.0) + float4(0.5));
                    int _18594 = in.m_479 + 26;
                    int2 _19196 = int2(_89.get_width(), _89.get_height());
                    int _19197 = _19196.x;
                    uint4 _19211 = uint4((_89.read(uint2(int2(spvSMod(_18594, _19197), _18594 / _19197)), 0) * 255.0) + float4(0.5));
                    int _18601 = in.m_479 + 27;
                    int2 _19243 = int2(_89.get_width(), _89.get_height());
                    int _19244 = _19243.x;
                    uint4 _19258 = uint4((_89.read(uint2(int2(spvSMod(_18601, _19244), _18601 / _19244)), 0) * 255.0) + float4(0.5));
                    int _18607 = in.m_479 + 28;
                    int2 _19290 = int2(_89.get_width(), _89.get_height());
                    int _19291 = _19290.x;
                    uint4 _19305 = uint4((_89.read(uint2(int2(spvSMod(_18607, _19291), _18607 / _19291)), 0) * 255.0) + float4(0.5));
                    int _18611 = in.m_479 + 29;
                    int2 _19337 = int2(_89.get_width(), _89.get_height());
                    int _19338 = _19337.x;
                    uint4 _19352 = uint4((_89.read(uint2(int2(spvSMod(_18611, _19338), _18611 / _19338)), 0) * 255.0) + float4(0.5));
                    int _18617 = in.m_479 + 30;
                    int2 _19384 = int2(_89.get_width(), _89.get_height());
                    int _19385 = _19384.x;
                    uint4 _19399 = uint4((_89.read(uint2(int2(spvSMod(_18617, _19385), _18617 / _19385)), 0) * 255.0) + float4(0.5));
                    int _18624 = in.m_479 + 31;
                    int2 _19431 = int2(_89.get_width(), _89.get_height());
                    int _19432 = _19431.x;
                    uint4 _19446 = uint4((_89.read(uint2(int2(spvSMod(_18624, _19432), _18624 / _19432)), 0) * 255.0) + float4(0.5));
                    int _18631 = in.m_479 + 32;
                    int2 _19478 = int2(_89.get_width(), _89.get_height());
                    int _19479 = _19478.x;
                    uint4 _19493 = uint4((_89.read(uint2(int2(spvSMod(_18631, _19479), _18631 / _19479)), 0) * 255.0) + float4(0.5));
                    int _18637 = in.m_479 + 33;
                    int2 _19525 = int2(_89.get_width(), _89.get_height());
                    int _19526 = _19525.x;
                    uint4 _19540 = uint4((_89.read(uint2(int2(spvSMod(_18637, _19526), _18637 / _19526)), 0) * 255.0) + float4(0.5));
                    int _18641 = in.m_479 + 34;
                    int2 _19572 = int2(_89.get_width(), _89.get_height());
                    int _19573 = _19572.x;
                    uint4 _19587 = uint4((_89.read(uint2(int2(spvSMod(_18641, _19573), _18641 / _19573)), 0) * 255.0) + float4(0.5));
                    int _18647 = in.m_479 + 35;
                    int2 _19619 = int2(_89.get_width(), _89.get_height());
                    int _19620 = _19619.x;
                    uint4 _19634 = uint4((_89.read(uint2(int2(spvSMod(_18647, _19620), _18647 / _19620)), 0) * 255.0) + float4(0.5));
                    int _18654 = in.m_479 + 36;
                    int2 _19666 = int2(_89.get_width(), _89.get_height());
                    int _19667 = _19666.x;
                    uint4 _19681 = uint4((_89.read(uint2(int2(spvSMod(_18654, _19667), _18654 / _19667)), 0) * 255.0) + float4(0.5));
                    int _18661 = in.m_479 + 37;
                    int2 _19713 = int2(_89.get_width(), _89.get_height());
                    int _19714 = _19713.x;
                    uint4 _19728 = uint4((_89.read(uint2(int2(spvSMod(_18661, _19714), _18661 / _19714)), 0) * 255.0) + float4(0.5));
                    int _18667 = in.m_479 + 38;
                    int2 _19760 = int2(_89.get_width(), _89.get_height());
                    int _19761 = _19760.x;
                    uint4 _19775 = uint4((_89.read(uint2(int2(spvSMod(_18667, _19761), _18667 / _19761)), 0) * 255.0) + float4(0.5));
                    float4 _18674 = float4(((((as_type<float>(((_18882.x | (_18882.y << 8u)) | (_18882.z << 16u)) | (_18882.w << 24u)) * _21259.x) + (as_type<float>(((_18929.x | (_18929.y << 8u)) | (_18929.z << 16u)) | (_18929.w << 24u)) * _21259.y)) + (as_type<float>(((_18976.x | (_18976.y << 8u)) | (_18976.z << 16u)) | (_18976.w << 24u)) * _21259.z)) + (as_type<float>(((_19023.x | (_19023.y << 8u)) | (_19023.z << 16u)) | (_19023.w << 24u)) * _18536)) + as_type<float>(((_19070.x | (_19070.y << 8u)) | (_19070.z << 16u)) | (_19070.w << 24u)), ((((as_type<float>(((_19117.x | (_19117.y << 8u)) | (_19117.z << 16u)) | (_19117.w << 24u)) * _21259.x) + (as_type<float>(((_19164.x | (_19164.y << 8u)) | (_19164.z << 16u)) | (_19164.w << 24u)) * _21259.y)) + (as_type<float>(((_19211.x | (_19211.y << 8u)) | (_19211.z << 16u)) | (_19211.w << 24u)) * _21259.z)) + (as_type<float>(((_19258.x | (_19258.y << 8u)) | (_19258.z << 16u)) | (_19258.w << 24u)) * _18536)) + as_type<float>(((_19305.x | (_19305.y << 8u)) | (_19305.z << 16u)) | (_19305.w << 24u)), ((((as_type<float>(((_19352.x | (_19352.y << 8u)) | (_19352.z << 16u)) | (_19352.w << 24u)) * _21259.x) + (as_type<float>(((_19399.x | (_19399.y << 8u)) | (_19399.z << 16u)) | (_19399.w << 24u)) * _21259.y)) + (as_type<float>(((_19446.x | (_19446.y << 8u)) | (_19446.z << 16u)) | (_19446.w << 24u)) * _21259.z)) + (as_type<float>(((_19493.x | (_19493.y << 8u)) | (_19493.z << 16u)) | (_19493.w << 24u)) * _18536)) + as_type<float>(((_19540.x | (_19540.y << 8u)) | (_19540.z << 16u)) | (_19540.w << 24u)), ((((as_type<float>(((_19587.x | (_19587.y << 8u)) | (_19587.z << 16u)) | (_19587.w << 24u)) * _21259.x) + (as_type<float>(((_19634.x | (_19634.y << 8u)) | (_19634.z << 16u)) | (_19634.w << 24u)) * _21259.y)) + (as_type<float>(((_19681.x | (_19681.y << 8u)) | (_19681.z << 16u)) | (_19681.w << 24u)) * _21259.z)) + (as_type<float>(((_19728.x | (_19728.y << 8u)) | (_19728.z << 16u)) | (_19728.w << 24u)) * _18536)) + as_type<float>(((_19775.x | (_19775.y << 8u)) | (_19775.z << 16u)) | (_19775.w << 24u)));
                    float4 _18677 = fast::clamp(_18674, float4(0.0), float4(1.0));
                    float _18681 = _18677.w;
                    _21260 = float4(_18677.xyz * _18681, _18681);
                    break;
                } while(false);
                _21261 = _21260;
            }
            else
            {
                _21261 = _978.sample(_978Smplr, mix(_17903.xy, _17903.zw, _1778 / _1783));
            }
            float4 _21279;
            if (_1523)
            {
                _21279 = _21258 * _21261;
            }
            else
            {
                if (!_1525)
                {
                    int _1833 = in.m_479 + 3;
                    int2 _19812 = int2(_89.get_width(), _89.get_height());
                    int _19813 = _19812.x;
                    uint4 _19827 = uint4((_89.read(uint2(int2(spvSMod(_1833, _19813), _1833 / _19813)), 0) * 255.0) + float4(0.5));
                    float _1837 = as_type<float>(((_19827.x | (_19827.y << 8u)) | (_19827.z << 16u)) | (_19827.w << 24u)) * _21246;
                    out.m_1291 = float4((_21258.xyz * _21261.xyz) * _1837, (_21258.w * _21261.w) * _1837);
                    break;
                }
                float4 _21233 = _21258;
                _21233.w = _21258.w * _21261.w;
                _21279 = _21233;
            }
            _21278 = _21279;
        }
        else
        {
            _21278 = _21258;
        }
        int _1862 = in.m_479 + 3;
        int2 _19859 = int2(_89.get_width(), _89.get_height());
        int _19860 = _19859.x;
        uint4 _19874 = uint4((_89.read(uint2(int2(spvSMod(_1862, _19860), _1862 / _19860)), 0) * 255.0) + float4(0.5));
        out.m_1291 = float4(_21278.xyz, (_21278.w * as_type<float>(((_19874.x | (_19874.y << 8u)) | (_19874.z << 16u)) | (_19874.w << 24u))) * _21246);
        break;
    } while(false);
    return out;
}

