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

constant bool _5361 = {};

struct main0_out
{
    float4 m_792 [[color(0)]];
};

struct main0_in
{
    float2 m_282 [[user(locn0)]];
    int m_453 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _63 [[texture(0)]], texture2d<float> _768 [[texture(1)]], sampler _63Smplr [[sampler(0)]], sampler _768Smplr [[sampler(1)]])
{
    main0_out out = {};
    int2 _851 = int2(_63.get_width(), _63.get_height());
    int _852 = _851.x;
    uint4 _866 = uint4((_63.read(uint2(int2(spvSMod(in.m_453, _852), in.m_453 / _852)), 0) * 255.0) + float4(0.5));
    int _681 = int(((_866.x | (_866.y << 8u)) | (_866.z << 16u)) | (_866.w << 24u));
    int _685 = in.m_453 + 10;
    float _5301;
    _5301 = 0.0;
    bool _5357;
    float _5414;
    bool _5360;
    for (int _5300 = 0; _5300 < 4; _5360 = _5357, _5301 = _5414, _5300++)
    {
        float2 _709 = in.m_282 + ((float2(float(_5300 & 1), float(_5300 >> 1)) * 0.5) - float2(0.25));
        do
        {
            int _907 = in.m_453 + 1;
            int2 _1113 = int2(_63.get_width(), _63.get_height());
            int _1114 = _1113.x;
            uint4 _1128 = uint4((_63.read(uint2(int2(spvSMod(_907, _1114), _907 / _1114)), 0) * 255.0) + float4(0.5));
            int _909 = int(((_1128.x | (_1128.y << 8u)) | (_1128.z << 16u)) | (_1128.w << 24u));
            bool _5336;
            bool _5358;
            int _5326 = _909;
            for (;;)
            {
                if (_5326 != 0)
                {
                    int _916 = _5326 + 1;
                    int2 _1191 = int2(_63.get_width(), _63.get_height());
                    int _1192 = _1191.x;
                    uint4 _1206 = uint4((_63.read(uint2(int2(spvSMod(_916, _1192), _916 / _1192)), 0) * 255.0) + float4(0.5));
                    int _1157 = _5326 + 2;
                    int2 _1238 = int2(_63.get_width(), _63.get_height());
                    int _1239 = _1238.x;
                    uint4 _1253 = uint4((_63.read(uint2(int2(spvSMod(_1157, _1239), _1157 / _1239)), 0) * 255.0) + float4(0.5));
                    int _1140 = _5326 + 3;
                    int2 _1295 = int2(_63.get_width(), _63.get_height());
                    int _1296 = _1295.x;
                    uint4 _1310 = uint4((_63.read(uint2(int2(spvSMod(_1140, _1296), _1140 / _1296)), 0) * 255.0) + float4(0.5));
                    int _1261 = _5326 + 4;
                    int2 _1342 = int2(_63.get_width(), _63.get_height());
                    int _1343 = _1342.x;
                    uint4 _1357 = uint4((_63.read(uint2(int2(spvSMod(_1261, _1343), _1261 / _1343)), 0) * 255.0) + float4(0.5));
                    int _1147 = _5326 + 5;
                    int2 _1399 = int2(_63.get_width(), _63.get_height());
                    int _1400 = _1399.x;
                    uint4 _1414 = uint4((_63.read(uint2(int2(spvSMod(_1147, _1400), _1147 / _1400)), 0) * 255.0) + float4(0.5));
                    int _1365 = _5326 + 6;
                    int2 _1446 = int2(_63.get_width(), _63.get_height());
                    int _1447 = _1446.x;
                    uint4 _1461 = uint4((_63.read(uint2(int2(spvSMod(_1365, _1447), _1365 / _1447)), 0) * 255.0) + float4(0.5));
                    float2 _1149 = ((float2(as_type<float>(((_1206.x | (_1206.y << 8u)) | (_1206.z << 16u)) | (_1206.w << 24u)), as_type<float>(((_1253.x | (_1253.y << 8u)) | (_1253.z << 16u)) | (_1253.w << 24u))) * _709.x) + (float2(as_type<float>(((_1310.x | (_1310.y << 8u)) | (_1310.z << 16u)) | (_1310.w << 24u)), as_type<float>(((_1357.x | (_1357.y << 8u)) | (_1357.z << 16u)) | (_1357.w << 24u))) * _709.y)) + float2(as_type<float>(((_1414.x | (_1414.y << 8u)) | (_1414.z << 16u)) | (_1414.w << 24u)), as_type<float>(((_1461.x | (_1461.y << 8u)) | (_1461.z << 16u)) | (_1461.w << 24u)));
                    int _920 = _5326 + 7;
                    int2 _1517 = int2(_63.get_width(), _63.get_height());
                    int _1518 = _1517.x;
                    uint4 _1532 = uint4((_63.read(uint2(int2(spvSMod(_920, _1518), _920 / _1518)), 0) * 255.0) + float4(0.5));
                    int _1483 = _5326 + 8;
                    int2 _1564 = int2(_63.get_width(), _63.get_height());
                    int _1565 = _1564.x;
                    uint4 _1579 = uint4((_63.read(uint2(int2(spvSMod(_1483, _1565), _1483 / _1565)), 0) * 255.0) + float4(0.5));
                    int _1469 = _5326 + 9;
                    int2 _1621 = int2(_63.get_width(), _63.get_height());
                    int _1622 = _1621.x;
                    uint4 _1636 = uint4((_63.read(uint2(int2(spvSMod(_1469, _1622), _1469 / _1622)), 0) * 255.0) + float4(0.5));
                    int _1587 = _5326 + 10;
                    int2 _1668 = int2(_63.get_width(), _63.get_height());
                    int _1669 = _1668.x;
                    uint4 _1683 = uint4((_63.read(uint2(int2(spvSMod(_1587, _1669), _1587 / _1669)), 0) * 255.0) + float4(0.5));
                    float4 _1475 = float4(as_type<float>(((_1532.x | (_1532.y << 8u)) | (_1532.z << 16u)) | (_1532.w << 24u)), as_type<float>(((_1579.x | (_1579.y << 8u)) | (_1579.z << 16u)) | (_1579.w << 24u)), as_type<float>(((_1636.x | (_1636.y << 8u)) | (_1636.z << 16u)) | (_1636.w << 24u)), as_type<float>(((_1683.x | (_1683.y << 8u)) | (_1683.z << 16u)) | (_1683.w << 24u)));
                    int _923 = _5326 + 11;
                    int2 _1739 = int2(_63.get_width(), _63.get_height());
                    int _1740 = _1739.x;
                    uint4 _1754 = uint4((_63.read(uint2(int2(spvSMod(_923, _1740), _923 / _1740)), 0) * 255.0) + float4(0.5));
                    int _1705 = _5326 + 12;
                    int2 _1786 = int2(_63.get_width(), _63.get_height());
                    int _1787 = _1786.x;
                    uint4 _1801 = uint4((_63.read(uint2(int2(spvSMod(_1705, _1787), _1705 / _1787)), 0) * 255.0) + float4(0.5));
                    int _1691 = _5326 + 13;
                    int2 _1843 = int2(_63.get_width(), _63.get_height());
                    int _1844 = _1843.x;
                    uint4 _1858 = uint4((_63.read(uint2(int2(spvSMod(_1691, _1844), _1691 / _1844)), 0) * 255.0) + float4(0.5));
                    int _1809 = _5326 + 14;
                    int2 _1890 = int2(_63.get_width(), _63.get_height());
                    int _1891 = _1890.x;
                    uint4 _1905 = uint4((_63.read(uint2(int2(spvSMod(_1809, _1891), _1809 / _1891)), 0) * 255.0) + float4(0.5));
                    bool _5330;
                    do
                    {
                        bool _1922 = any(_1149 < _1475.xy);
                        bool _1931;
                        if (!_1922)
                        {
                            _1931 = any(_1149 >= _1475.zw);
                        }
                        else
                        {
                            _1931 = _1922;
                        }
                        if (_1931)
                        {
                            _5330 = false;
                            break;
                        }
                        float2 _1939 = (_1475.zw - _1475.xy) * 0.5;
                        float2 _1945 = _1149 - (_1475.xy + _1939);
                        float _5329;
                        if (_1945.y < 0.0)
                        {
                            _5329 = (_1945.x < 0.0) ? as_type<float>(((_1754.x | (_1754.y << 8u)) | (_1754.z << 16u)) | (_1754.w << 24u)) : as_type<float>(((_1801.x | (_1801.y << 8u)) | (_1801.z << 16u)) | (_1801.w << 24u));
                        }
                        else
                        {
                            _5329 = (_1945.x < 0.0) ? as_type<float>(((_1905.x | (_1905.y << 8u)) | (_1905.z << 16u)) | (_1905.w << 24u)) : as_type<float>(((_1858.x | (_1858.y << 8u)) | (_1858.z << 16u)) | (_1858.w << 24u));
                        }
                        float2 _1983 = fast::max((abs(_1945) - _1939) + float2(_5329), float2(0.0));
                        _5330 = dot(_1983, _1983) <= (_5329 * _5329);
                        break;
                    } while(false);
                    if (!_5330)
                    {
                        _5358 = false;
                        _5336 = true;
                        break;
                    }
                    int2 _2018 = int2(_63.get_width(), _63.get_height());
                    int _2019 = _2018.x;
                    uint4 _2033 = uint4((_63.read(uint2(int2(spvSMod(_5326, _2019), _5326 / _2019)), 0) * 255.0) + float4(0.5));
                    _5326 = int(((_2033.x | (_2033.y << 8u)) | (_2033.z << 16u)) | (_2033.w << 24u));
                    continue;
                }
                else
                {
                    _5358 = _5360;
                    _5336 = false;
                    break;
                }
            }
            if (_5336)
            {
                _5357 = _5358;
                break;
            }
            int _938 = in.m_453 + 4;
            int2 _2096 = int2(_63.get_width(), _63.get_height());
            int _2097 = _2096.x;
            uint4 _2111 = uint4((_63.read(uint2(int2(spvSMod(_938, _2097), _938 / _2097)), 0) * 255.0) + float4(0.5));
            int _2062 = in.m_453 + 5;
            int2 _2143 = int2(_63.get_width(), _63.get_height());
            int _2144 = _2143.x;
            uint4 _2158 = uint4((_63.read(uint2(int2(spvSMod(_2062, _2144), _2062 / _2144)), 0) * 255.0) + float4(0.5));
            int _2045 = in.m_453 + 6;
            int2 _2200 = int2(_63.get_width(), _63.get_height());
            int _2201 = _2200.x;
            uint4 _2215 = uint4((_63.read(uint2(int2(spvSMod(_2045, _2201), _2045 / _2201)), 0) * 255.0) + float4(0.5));
            int _2166 = in.m_453 + 7;
            int2 _2247 = int2(_63.get_width(), _63.get_height());
            int _2248 = _2247.x;
            uint4 _2262 = uint4((_63.read(uint2(int2(spvSMod(_2166, _2248), _2166 / _2248)), 0) * 255.0) + float4(0.5));
            int _2052 = in.m_453 + 8;
            int2 _2304 = int2(_63.get_width(), _63.get_height());
            int _2305 = _2304.x;
            uint4 _2319 = uint4((_63.read(uint2(int2(spvSMod(_2052, _2305), _2052 / _2305)), 0) * 255.0) + float4(0.5));
            int _2270 = in.m_453 + 9;
            int2 _2351 = int2(_63.get_width(), _63.get_height());
            int _2352 = _2351.x;
            uint4 _2366 = uint4((_63.read(uint2(int2(spvSMod(_2270, _2352), _2270 / _2352)), 0) * 255.0) + float4(0.5));
            float2 _2054 = ((float2(as_type<float>(((_2111.x | (_2111.y << 8u)) | (_2111.z << 16u)) | (_2111.w << 24u)), as_type<float>(((_2158.x | (_2158.y << 8u)) | (_2158.z << 16u)) | (_2158.w << 24u))) * _709.x) + (float2(as_type<float>(((_2215.x | (_2215.y << 8u)) | (_2215.z << 16u)) | (_2215.w << 24u)), as_type<float>(((_2262.x | (_2262.y << 8u)) | (_2262.z << 16u)) | (_2262.w << 24u))) * _709.y)) + float2(as_type<float>(((_2319.x | (_2319.y << 8u)) | (_2319.z << 16u)) | (_2319.w << 24u)), as_type<float>(((_2366.x | (_2366.y << 8u)) | (_2366.z << 16u)) | (_2366.w << 24u)));
            int2 _2422 = int2(_63.get_width(), _63.get_height());
            int _2423 = _2422.x;
            uint4 _2437 = uint4((_63.read(uint2(int2(spvSMod(_685, _2423), _685 / _2423)), 0) * 255.0) + float4(0.5));
            int _2388 = in.m_453 + 11;
            int2 _2469 = int2(_63.get_width(), _63.get_height());
            int _2470 = _2469.x;
            uint4 _2484 = uint4((_63.read(uint2(int2(spvSMod(_2388, _2470), _2388 / _2470)), 0) * 255.0) + float4(0.5));
            int _2374 = in.m_453 + 12;
            int2 _2526 = int2(_63.get_width(), _63.get_height());
            int _2527 = _2526.x;
            uint4 _2541 = uint4((_63.read(uint2(int2(spvSMod(_2374, _2527), _2374 / _2527)), 0) * 255.0) + float4(0.5));
            int _2492 = in.m_453 + 13;
            int2 _2573 = int2(_63.get_width(), _63.get_height());
            int _2574 = _2573.x;
            uint4 _2588 = uint4((_63.read(uint2(int2(spvSMod(_2492, _2574), _2492 / _2574)), 0) * 255.0) + float4(0.5));
            float4 _2380 = float4(as_type<float>(((_2437.x | (_2437.y << 8u)) | (_2437.z << 16u)) | (_2437.w << 24u)), as_type<float>(((_2484.x | (_2484.y << 8u)) | (_2484.z << 16u)) | (_2484.w << 24u)), as_type<float>(((_2541.x | (_2541.y << 8u)) | (_2541.z << 16u)) | (_2541.w << 24u)), as_type<float>(((_2588.x | (_2588.y << 8u)) | (_2588.z << 16u)) | (_2588.w << 24u)));
            if (_681 == 3)
            {
                int _947 = in.m_453 + 16;
                int _949 = in.m_453 + 14;
                int2 _2614 = int2(_63.get_width(), _63.get_height());
                int _2615 = _2614.x;
                uint4 _2629 = uint4((_63.read(uint2(int2(spvSMod(_949, _2615), _949 / _2615)), 0) * 255.0) + float4(0.5));
                int _953 = _947 + (int(((_2629.x | (_2629.y << 8u)) | (_2629.z << 16u)) | (_2629.w << 24u)) * 4);
                int _5352;
                _5352 = 0;
                int _5415;
                for (int _5351 = _947; _5351 < _953; _5352 = _5415, _5351 += 4)
                {
                    int2 _2685 = int2(_63.get_width(), _63.get_height());
                    int _2686 = _2685.x;
                    uint4 _2700 = uint4((_63.read(uint2(int2(spvSMod(_5351, _2686), _5351 / _2686)), 0) * 255.0) + float4(0.5));
                    float _2659 = as_type<float>(((_2700.x | (_2700.y << 8u)) | (_2700.z << 16u)) | (_2700.w << 24u));
                    int _2651 = _5351 + 1;
                    int2 _2732 = int2(_63.get_width(), _63.get_height());
                    int _2733 = _2732.x;
                    uint4 _2747 = uint4((_63.read(uint2(int2(spvSMod(_2651, _2733), _2651 / _2733)), 0) * 255.0) + float4(0.5));
                    float _2706 = as_type<float>(((_2747.x | (_2747.y << 8u)) | (_2747.z << 16u)) | (_2747.w << 24u));
                    int _2637 = _5351 + 2;
                    int2 _2789 = int2(_63.get_width(), _63.get_height());
                    int _2790 = _2789.x;
                    uint4 _2804 = uint4((_63.read(uint2(int2(spvSMod(_2637, _2790), _2637 / _2790)), 0) * 255.0) + float4(0.5));
                    int _2755 = _5351 + 3;
                    int2 _2836 = int2(_63.get_width(), _63.get_height());
                    int _2837 = _2836.x;
                    uint4 _2851 = uint4((_63.read(uint2(int2(spvSMod(_2755, _2837), _2755 / _2837)), 0) * 255.0) + float4(0.5));
                    float _2810 = as_type<float>(((_2851.x | (_2851.y << 8u)) | (_2851.z << 16u)) | (_2851.w << 24u));
                    bool _974 = (_2706 <= _2054.y) != (_2810 <= _2054.y);
                    bool _1000;
                    if (_974)
                    {
                        _1000 = (_2659 + (((_2054.y - _2706) * (as_type<float>(((_2804.x | (_2804.y << 8u)) | (_2804.z << 16u)) | (_2804.w << 24u)) - _2659)) / (_2810 - _2706))) > _2054.x;
                    }
                    else
                    {
                        _1000 = _974;
                    }
                    if (_1000)
                    {
                        _5415 = _5352 + ((_2810 > _2706) ? 1 : (-1));
                    }
                    else
                    {
                        _5415 = _5352;
                    }
                }
                int _1016 = in.m_453 + 15;
                int2 _2877 = int2(_63.get_width(), _63.get_height());
                int _2878 = _2877.x;
                uint4 _2892 = uint4((_63.read(uint2(int2(spvSMod(_1016, _2878), _1016 / _2878)), 0) * 255.0) + float4(0.5));
                bool _5353;
                if ((((_2892.x | (_2892.y << 8u)) | (_2892.z << 16u)) | (_2892.w << 24u)) == 0u)
                {
                    _5353 = _5352 != 0;
                }
                else
                {
                    _5353 = (_5352 & 1) != 0;
                }
                _5357 = _5353;
                break;
            }
            if (((_681 == 4) || (_681 == 5)) || (_681 == 0))
            {
                bool _1042 = all(_2054 >= _2380.xy);
                bool _1050;
                if (_1042)
                {
                    _1050 = all(_2054 < _2380.zw);
                }
                else
                {
                    _1050 = _1042;
                }
                _5357 = _1050;
                break;
            }
            int _1053 = in.m_453 + 14;
            int2 _2948 = int2(_63.get_width(), _63.get_height());
            int _2949 = _2948.x;
            uint4 _2963 = uint4((_63.read(uint2(int2(spvSMod(_1053, _2949), _1053 / _2949)), 0) * 255.0) + float4(0.5));
            float _2922 = as_type<float>(((_2963.x | (_2963.y << 8u)) | (_2963.z << 16u)) | (_2963.w << 24u));
            int _2914 = in.m_453 + 15;
            int2 _2995 = int2(_63.get_width(), _63.get_height());
            int _2996 = _2995.x;
            uint4 _3010 = uint4((_63.read(uint2(int2(spvSMod(_2914, _2996), _2914 / _2996)), 0) * 255.0) + float4(0.5));
            float _2969 = as_type<float>(((_3010.x | (_3010.y << 8u)) | (_3010.z << 16u)) | (_3010.w << 24u));
            int _2900 = in.m_453 + 16;
            int2 _3052 = int2(_63.get_width(), _63.get_height());
            int _3053 = _3052.x;
            uint4 _3067 = uint4((_63.read(uint2(int2(spvSMod(_2900, _3053), _2900 / _3053)), 0) * 255.0) + float4(0.5));
            float _3026 = as_type<float>(((_3067.x | (_3067.y << 8u)) | (_3067.z << 16u)) | (_3067.w << 24u));
            int _3018 = in.m_453 + 17;
            int2 _3099 = int2(_63.get_width(), _63.get_height());
            int _3100 = _3099.x;
            uint4 _3114 = uint4((_63.read(uint2(int2(spvSMod(_3018, _3100), _3018 / _3100)), 0) * 255.0) + float4(0.5));
            float _3073 = as_type<float>(((_3114.x | (_3114.y << 8u)) | (_3114.z << 16u)) | (_3114.w << 24u));
            bool _5346;
            do
            {
                bool _3131 = any(_2054 < _2380.xy);
                bool _3140;
                if (!_3131)
                {
                    _3140 = any(_2054 >= _2380.zw);
                }
                else
                {
                    _3140 = _3131;
                }
                if (_3140)
                {
                    _5346 = false;
                    break;
                }
                float2 _3148 = (_2380.zw - _2380.xy) * 0.5;
                float2 _3154 = _2054 - (_2380.xy + _3148);
                float _5345;
                if (_3154.y < 0.0)
                {
                    _5345 = (_3154.x < 0.0) ? _2922 : _2969;
                }
                else
                {
                    _5345 = (_3154.x < 0.0) ? _3073 : _3026;
                }
                float2 _3192 = fast::max((abs(_3154) - _3148) + float2(_5345), float2(0.0));
                _5346 = dot(_3192, _3192) <= (_5345 * _5345);
                break;
            } while(false);
            if (!_5346)
            {
                _5357 = false;
                break;
            }
            if (_681 != 2)
            {
                _5357 = true;
                break;
            }
            int _1067 = in.m_453 + 18;
            int2 _3233 = int2(_63.get_width(), _63.get_height());
            int _3234 = _3233.x;
            uint4 _3248 = uint4((_63.read(uint2(int2(spvSMod(_1067, _3234), _1067 / _3234)), 0) * 255.0) + float4(0.5));
            float _3207 = as_type<float>(((_3248.x | (_3248.y << 8u)) | (_3248.z << 16u)) | (_3248.w << 24u));
            float _1072 = -_3207;
            float4 _1076 = _2380 + float4(_3207, _3207, _1072, _1072);
            float4 _1082 = fast::max(float4(_2922, _2969, _3026, _3073) - float4(_3207), float4(0.0));
            bool _5350;
            do
            {
                float2 _3263 = _1076.xy;
                bool _3265 = any(_2054 < _3263);
                bool _3274;
                if (!_3265)
                {
                    _3274 = any(_2054 >= _1076.zw);
                }
                else
                {
                    _3274 = _3265;
                }
                if (_3274)
                {
                    _5350 = false;
                    break;
                }
                float2 _3282 = (_1076.zw - _3263) * 0.5;
                float2 _3288 = _2054 - (_3263 + _3282);
                float _5349;
                if (_3288.y < 0.0)
                {
                    float _5348;
                    if (_3288.x < 0.0)
                    {
                        _5348 = _1082.x;
                    }
                    else
                    {
                        _5348 = _1082.y;
                    }
                    _5349 = _5348;
                }
                else
                {
                    float _5347;
                    if (_3288.x < 0.0)
                    {
                        _5347 = _1082.w;
                    }
                    else
                    {
                        _5347 = _1082.z;
                    }
                    _5349 = _5347;
                }
                float2 _3326 = fast::max((abs(_3288) - _3282) + float2(_5349), float2(0.0));
                _5350 = dot(_3326, _3326) <= (_5349 * _5349);
                break;
            } while(false);
            _5357 = !_5350;
            break;
        } while(false);
        if (_5357)
        {
            _5414 = _5301 + 0.25;
        }
        else
        {
            _5414 = _5301;
        }
    }
    if (_5301 == 0.0)
    {
        discard_fragment();
    }
    int _729 = in.m_453 + 2;
    int2 _3361 = int2(_63.get_width(), _63.get_height());
    int _3362 = _3361.x;
    uint4 _3376 = uint4((_63.read(uint2(int2(spvSMod(_729, _3362), _729 / _3362)), 0) * 255.0) + float4(0.5));
    int _732 = int(((_3376.x | (_3376.y << 8u)) | (_3376.z << 16u)) | (_3376.w << 24u));
    float4 _5313;
    do
    {
        int2 _3578 = int2(_63.get_width(), _63.get_height());
        int _3579 = _3578.x;
        uint4 _3593 = uint4((_63.read(uint2(int2(spvSMod(_732, _3579), _732 / _3579)), 0) * 255.0) + float4(0.5));
        int _3408 = int(((_3593.x | (_3593.y << 8u)) | (_3593.z << 16u)) | (_3593.w << 24u));
        if (_3408 == 0)
        {
            int _3413 = _732 + 1;
            int2 _3607 = int2(_63.get_width(), _63.get_height());
            int _3608 = _3607.x;
            _5313 = float4(uint4((_63.read(uint2(int2(spvSMod(_3413, _3608), _3413 / _3608)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
            break;
        }
        int _3418 = _732 + 1;
        int2 _3664 = int2(_63.get_width(), _63.get_height());
        int _3665 = _3664.x;
        uint4 _3679 = uint4((_63.read(uint2(int2(spvSMod(_3418, _3665), _3418 / _3665)), 0) * 255.0) + float4(0.5));
        int _3630 = _732 + 2;
        int2 _3711 = int2(_63.get_width(), _63.get_height());
        int _3712 = _3711.x;
        uint4 _3726 = uint4((_63.read(uint2(int2(spvSMod(_3630, _3712), _3630 / _3712)), 0) * 255.0) + float4(0.5));
        float2 _3420 = in.m_282 - float2(as_type<float>(((_3679.x | (_3679.y << 8u)) | (_3679.z << 16u)) | (_3679.w << 24u)), as_type<float>(((_3726.x | (_3726.y << 8u)) | (_3726.z << 16u)) | (_3726.w << 24u)));
        int _3422 = _732 + 3;
        int2 _3768 = int2(_63.get_width(), _63.get_height());
        int _3769 = _3768.x;
        uint4 _3783 = uint4((_63.read(uint2(int2(spvSMod(_3422, _3769), _3422 / _3769)), 0) * 255.0) + float4(0.5));
        float _3742 = as_type<float>(((_3783.x | (_3783.y << 8u)) | (_3783.z << 16u)) | (_3783.w << 24u));
        int _3734 = _732 + 4;
        int2 _3815 = int2(_63.get_width(), _63.get_height());
        int _3816 = _3815.x;
        uint4 _3830 = uint4((_63.read(uint2(int2(spvSMod(_3734, _3816), _3734 / _3816)), 0) * 255.0) + float4(0.5));
        float _5302;
        if (_3408 == 1)
        {
            _5302 = dot(_3420, float2(_3742, as_type<float>(((_3830.x | (_3830.y << 8u)) | (_3830.z << 16u)) | (_3830.w << 24u))));
        }
        else
        {
            float _5303;
            if (_3408 == 2)
            {
                _5303 = length(_3420) * _3742;
            }
            else
            {
                _5303 = fract(((precise::atan2(_3420.y, _3420.x) * 0.15915493667125701904296875) + 0.5) - _3742);
            }
            _5302 = _5303;
        }
        int _3454 = _732 + 5;
        int2 _3856 = int2(_63.get_width(), _63.get_height());
        int _3857 = _3856.x;
        uint4 _3871 = uint4((_63.read(uint2(int2(spvSMod(_3454, _3857), _3454 / _3857)), 0) * 255.0) + float4(0.5));
        int _3456 = int(((_3871.x | (_3871.y << 8u)) | (_3871.z << 16u)) | (_3871.w << 24u));
        float _5304;
        if (_3456 == 1)
        {
            _5304 = fract(_5302);
        }
        else
        {
            _5304 = _5302;
        }
        float _5305;
        if (_3456 == 2)
        {
            _5305 = 1.0 - abs(mod(_5304, 2.0) - 1.0);
        }
        else
        {
            _5305 = _5304;
        }
        int _3473 = _732 + 6;
        int2 _3897 = int2(_63.get_width(), _63.get_height());
        int _3898 = _3897.x;
        uint4 _3912 = uint4((_63.read(uint2(int2(spvSMod(_3473, _3898), _3473 / _3898)), 0) * 255.0) + float4(0.5));
        int _3475 = int(((_3912.x | (_3912.y << 8u)) | (_3912.z << 16u)) | (_3912.w << 24u));
        int _3477 = _732 + 7;
        if (_3475 == 0)
        {
            _5313 = float4(0.0);
            break;
        }
        if ((_3475 == 1) || (_5305 <= 0.0))
        {
            int _3489 = _732 + 8;
            int2 _3926 = int2(_63.get_width(), _63.get_height());
            int _3927 = _3926.x;
            _5313 = float4(uint4((_63.read(uint2(int2(spvSMod(_3489, _3927), _3489 / _3927)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
            break;
        }
        if (_5305 >= 1.0)
        {
            int _3499 = (_3477 + (2 * _3475)) - 1;
            int2 _3955 = int2(_63.get_width(), _63.get_height());
            int _3956 = _3955.x;
            _5313 = float4(uint4((_63.read(uint2(int2(spvSMod(_3499, _3956), _3499 / _3956)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
            break;
        }
        int _5308;
        _5308 = _3477;
        int _5306 = 1;
        for (;;)
        {
            bool _3507 = _5306 < (_3475 - 1);
            bool _3515;
            if (_3507)
            {
                int _3511 = _5308 + 2;
                int2 _4002 = int2(_63.get_width(), _63.get_height());
                int _4003 = _4002.x;
                uint4 _4017 = uint4((_63.read(uint2(int2(spvSMod(_3511, _4003), _3511 / _4003)), 0) * 255.0) + float4(0.5));
                _3515 = _5305 > as_type<float>(((_4017.x | (_4017.y << 8u)) | (_4017.z << 16u)) | (_4017.w << 24u));
            }
            else
            {
                _3515 = _3507;
            }
            if (_3515)
            {
                _5308 += 2;
                _5306++;
                continue;
            }
            else
            {
                break;
            }
        }
        int2 _4049 = int2(_63.get_width(), _63.get_height());
        int _4050 = _4049.x;
        uint4 _4064 = uint4((_63.read(uint2(int2(spvSMod(_5308, _4050), _5308 / _4050)), 0) * 255.0) + float4(0.5));
        float _4023 = as_type<float>(((_4064.x | (_4064.y << 8u)) | (_4064.z << 16u)) | (_4064.w << 24u));
        int _3526 = _5308 + 2;
        int2 _4096 = int2(_63.get_width(), _63.get_height());
        int _4097 = _4096.x;
        uint4 _4111 = uint4((_63.read(uint2(int2(spvSMod(_3526, _4097), _3526 / _4097)), 0) * 255.0) + float4(0.5));
        float _4070 = as_type<float>(((_4111.x | (_4111.y << 8u)) | (_4111.z << 16u)) | (_4111.w << 24u));
        int _3529 = _5308 + 1;
        int2 _4125 = int2(_63.get_width(), _63.get_height());
        int _4126 = _4125.x;
        int _3532 = _5308 + 3;
        int2 _4154 = int2(_63.get_width(), _63.get_height());
        int _4155 = _4154.x;
        float _5311;
        if (_4070 > _4023)
        {
            _5311 = fast::clamp((_5305 - _4023) / (_4070 - _4023), 0.0, 1.0);
        }
        else
        {
            _5311 = 0.0;
        }
        _5313 = mix(float4(uint4((_63.read(uint2(int2(spvSMod(_3529, _4126), _3529 / _4126)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_63.read(uint2(int2(spvSMod(_3532, _4155), _3532 / _4155)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_5311));
        break;
    } while(false);
    bool _736 = _681 == 4;
    float4 _5314;
    if (_736 || (_681 == 5))
    {
        int2 _4225 = int2(_63.get_width(), _63.get_height());
        int _4226 = _4225.x;
        uint4 _4240 = uint4((_63.read(uint2(int2(spvSMod(_685, _4226), _685 / _4226)), 0) * 255.0) + float4(0.5));
        int _4191 = in.m_453 + 11;
        int2 _4272 = int2(_63.get_width(), _63.get_height());
        int _4273 = _4272.x;
        uint4 _4287 = uint4((_63.read(uint2(int2(spvSMod(_4191, _4273), _4191 / _4273)), 0) * 255.0) + float4(0.5));
        int _4177 = in.m_453 + 12;
        int2 _4329 = int2(_63.get_width(), _63.get_height());
        int _4330 = _4329.x;
        uint4 _4344 = uint4((_63.read(uint2(int2(spvSMod(_4177, _4330), _4177 / _4330)), 0) * 255.0) + float4(0.5));
        int _4295 = in.m_453 + 13;
        int2 _4376 = int2(_63.get_width(), _63.get_height());
        int _4377 = _4376.x;
        uint4 _4391 = uint4((_63.read(uint2(int2(spvSMod(_4295, _4377), _4295 / _4377)), 0) * 255.0) + float4(0.5));
        float4 _4183 = float4(as_type<float>(((_4240.x | (_4240.y << 8u)) | (_4240.z << 16u)) | (_4240.w << 24u)), as_type<float>(((_4287.x | (_4287.y << 8u)) | (_4287.z << 16u)) | (_4287.w << 24u)), as_type<float>(((_4344.x | (_4344.y << 8u)) | (_4344.z << 16u)) | (_4344.w << 24u)), as_type<float>(((_4391.x | (_4391.y << 8u)) | (_4391.z << 16u)) | (_4391.w << 24u)));
        int _748 = in.m_453 + 14;
        int2 _4447 = int2(_63.get_width(), _63.get_height());
        int _4448 = _4447.x;
        uint4 _4462 = uint4((_63.read(uint2(int2(spvSMod(_748, _4448), _748 / _4448)), 0) * 255.0) + float4(0.5));
        int _4413 = in.m_453 + 15;
        int2 _4494 = int2(_63.get_width(), _63.get_height());
        int _4495 = _4494.x;
        uint4 _4509 = uint4((_63.read(uint2(int2(spvSMod(_4413, _4495), _4413 / _4495)), 0) * 255.0) + float4(0.5));
        int _4399 = in.m_453 + 16;
        int2 _4551 = int2(_63.get_width(), _63.get_height());
        int _4552 = _4551.x;
        uint4 _4566 = uint4((_63.read(uint2(int2(spvSMod(_4399, _4552), _4399 / _4552)), 0) * 255.0) + float4(0.5));
        int _4517 = in.m_453 + 17;
        int2 _4598 = int2(_63.get_width(), _63.get_height());
        int _4599 = _4598.x;
        uint4 _4613 = uint4((_63.read(uint2(int2(spvSMod(_4517, _4599), _4517 / _4599)), 0) * 255.0) + float4(0.5));
        float4 _4405 = float4(as_type<float>(((_4462.x | (_4462.y << 8u)) | (_4462.z << 16u)) | (_4462.w << 24u)), as_type<float>(((_4509.x | (_4509.y << 8u)) | (_4509.z << 16u)) | (_4509.w << 24u)), as_type<float>(((_4566.x | (_4566.y << 8u)) | (_4566.z << 16u)) | (_4566.w << 24u)), as_type<float>(((_4613.x | (_4613.y << 8u)) | (_4613.z << 16u)) | (_4613.w << 24u)));
        int _753 = in.m_453 + 4;
        int2 _4676 = int2(_63.get_width(), _63.get_height());
        int _4677 = _4676.x;
        uint4 _4691 = uint4((_63.read(uint2(int2(spvSMod(_753, _4677), _753 / _4677)), 0) * 255.0) + float4(0.5));
        int _4642 = in.m_453 + 5;
        int2 _4723 = int2(_63.get_width(), _63.get_height());
        int _4724 = _4723.x;
        uint4 _4738 = uint4((_63.read(uint2(int2(spvSMod(_4642, _4724), _4642 / _4724)), 0) * 255.0) + float4(0.5));
        int _4625 = in.m_453 + 6;
        int2 _4780 = int2(_63.get_width(), _63.get_height());
        int _4781 = _4780.x;
        uint4 _4795 = uint4((_63.read(uint2(int2(spvSMod(_4625, _4781), _4625 / _4781)), 0) * 255.0) + float4(0.5));
        int _4746 = in.m_453 + 7;
        int2 _4827 = int2(_63.get_width(), _63.get_height());
        int _4828 = _4827.x;
        uint4 _4842 = uint4((_63.read(uint2(int2(spvSMod(_4746, _4828), _4746 / _4828)), 0) * 255.0) + float4(0.5));
        int _4632 = in.m_453 + 8;
        int2 _4884 = int2(_63.get_width(), _63.get_height());
        int _4885 = _4884.x;
        uint4 _4899 = uint4((_63.read(uint2(int2(spvSMod(_4632, _4885), _4632 / _4885)), 0) * 255.0) + float4(0.5));
        int _4850 = in.m_453 + 9;
        int2 _4931 = int2(_63.get_width(), _63.get_height());
        int _4932 = _4931.x;
        uint4 _4946 = uint4((_63.read(uint2(int2(spvSMod(_4850, _4932), _4850 / _4932)), 0) * 255.0) + float4(0.5));
        float2 _760 = (((float2(as_type<float>(((_4691.x | (_4691.y << 8u)) | (_4691.z << 16u)) | (_4691.w << 24u)), as_type<float>(((_4738.x | (_4738.y << 8u)) | (_4738.z << 16u)) | (_4738.w << 24u))) * in.m_282.x) + (float2(as_type<float>(((_4795.x | (_4795.y << 8u)) | (_4795.z << 16u)) | (_4795.w << 24u)), as_type<float>(((_4842.x | (_4842.y << 8u)) | (_4842.z << 16u)) | (_4842.w << 24u))) * in.m_282.y)) + float2(as_type<float>(((_4899.x | (_4899.y << 8u)) | (_4899.z << 16u)) | (_4899.w << 24u)), as_type<float>(((_4946.x | (_4946.y << 8u)) | (_4946.z << 16u)) | (_4946.w << 24u)))) - _4183.xy;
        float4 _776 = _768.sample(_768Smplr, mix(_4405.xy, _4405.zw, _760 / (_4183.zw - _4183.xy)));
        float4 _5315;
        if (_736)
        {
            _5315 = _5313 * _776;
        }
        else
        {
            float4 _5294 = _5313;
            _5294.w = _5313.w * _776.w;
            _5315 = _5294;
        }
        _5314 = _5315;
    }
    else
    {
        _5314 = _5313;
    }
    int _799 = in.m_453 + 3;
    int2 _4978 = int2(_63.get_width(), _63.get_height());
    int _4979 = _4978.x;
    uint4 _4993 = uint4((_63.read(uint2(int2(spvSMod(_799, _4979), _799 / _4979)), 0) * 255.0) + float4(0.5));
    out.m_792 = float4(_5314.xyz, (_5314.w * as_type<float>(((_4993.x | (_4993.y << 8u)) | (_4993.z << 16u)) | (_4993.w << 24u))) * _5301);
    return out;
}

