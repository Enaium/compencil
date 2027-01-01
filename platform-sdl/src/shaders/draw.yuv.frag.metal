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

constant bool _23579 = {};

struct main0_out
{
    float4 m_1656 [[color(0)]];
};

struct main0_in
{
    float2 m_491 [[user(locn0)]];
    int m_660 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _278 [[texture(0)]], texture2d<float> _1159 [[texture(1)]], texture2d<float> _1378 [[texture(2)]], sampler _278Smplr [[sampler(0)]], sampler _1159Smplr [[sampler(1)]], sampler _1378Smplr [[sampler(2)]])
{
    main0_out out = {};
    do
    {
        int2 _2297 = int2(_278.get_width(), _278.get_height());
        int _2298 = _2297.x;
        uint4 _2312 = uint4((_278.read(uint2(int2(spvSMod(in.m_660, _2298), in.m_660 / _2298)), 0) * 255.0) + float4(0.5));
        int _1567 = int(((_2312.x | (_2312.y << 8u)) | (_2312.z << 16u)) | (_2312.w << 24u));
        bool _1569 = _1567 == 0;
        bool _1578;
        if (_1569)
        {
            int _1573 = in.m_660 + 1;
            int2 _2338 = int2(_278.get_width(), _278.get_height());
            int _2339 = _2338.x;
            uint4 _2353 = uint4((_278.read(uint2(int2(spvSMod(_1573, _2339), _1573 / _2339)), 0) * 255.0) + float4(0.5));
            _1578 = int(((_2353.x | (_2353.y << 8u)) | (_2353.z << 16u)) | (_2353.w << 24u)) == 0;
        }
        else
        {
            _1578 = _1569;
        }
        if (_1578)
        {
            int _1583 = in.m_660 + 2;
            int2 _2379 = int2(_278.get_width(), _278.get_height());
            int _2380 = _2379.x;
            uint4 _2394 = uint4((_278.read(uint2(int2(spvSMod(_1583, _2380), _1583 / _2380)), 0) * 255.0) + float4(0.5));
            int _1586 = int(((_2394.x | (_2394.y << 8u)) | (_2394.z << 16u)) | (_2394.w << 24u));
            int2 _2420 = int2(_278.get_width(), _278.get_height());
            int _2421 = _2420.x;
            uint4 _2435 = uint4((_278.read(uint2(int2(spvSMod(_1586, _2421), _1586 / _2421)), 0) * 255.0) + float4(0.5));
            if (int(((_2435.x | (_2435.y << 8u)) | (_2435.z << 16u)) | (_2435.w << 24u)) == 0)
            {
                int _1596 = in.m_660 + 10;
                int2 _2491 = int2(_278.get_width(), _278.get_height());
                int _2492 = _2491.x;
                uint4 _2506 = uint4((_278.read(uint2(int2(spvSMod(_1596, _2492), _1596 / _2492)), 0) * 255.0) + float4(0.5));
                int _2457 = in.m_660 + 11;
                int2 _2538 = int2(_278.get_width(), _278.get_height());
                int _2539 = _2538.x;
                uint4 _2553 = uint4((_278.read(uint2(int2(spvSMod(_2457, _2539), _2457 / _2539)), 0) * 255.0) + float4(0.5));
                int _2443 = in.m_660 + 12;
                int2 _2595 = int2(_278.get_width(), _278.get_height());
                int _2596 = _2595.x;
                uint4 _2610 = uint4((_278.read(uint2(int2(spvSMod(_2443, _2596), _2443 / _2596)), 0) * 255.0) + float4(0.5));
                int _2561 = in.m_660 + 13;
                int2 _2642 = int2(_278.get_width(), _278.get_height());
                int _2643 = _2642.x;
                uint4 _2657 = uint4((_278.read(uint2(int2(spvSMod(_2561, _2643), _2561 / _2643)), 0) * 255.0) + float4(0.5));
                float4 _2449 = float4(as_type<float>(((_2506.x | (_2506.y << 8u)) | (_2506.z << 16u)) | (_2506.w << 24u)), as_type<float>(((_2553.x | (_2553.y << 8u)) | (_2553.z << 16u)) | (_2553.w << 24u)), as_type<float>(((_2610.x | (_2610.y << 8u)) | (_2610.z << 16u)) | (_2610.w << 24u)), as_type<float>(((_2657.x | (_2657.y << 8u)) | (_2657.z << 16u)) | (_2657.w << 24u)));
                int _1601 = in.m_660 + 4;
                int2 _2720 = int2(_278.get_width(), _278.get_height());
                int _2721 = _2720.x;
                uint4 _2735 = uint4((_278.read(uint2(int2(spvSMod(_1601, _2721), _1601 / _2721)), 0) * 255.0) + float4(0.5));
                int _2686 = in.m_660 + 5;
                int2 _2767 = int2(_278.get_width(), _278.get_height());
                int _2768 = _2767.x;
                uint4 _2782 = uint4((_278.read(uint2(int2(spvSMod(_2686, _2768), _2686 / _2768)), 0) * 255.0) + float4(0.5));
                int _2669 = in.m_660 + 6;
                int2 _2824 = int2(_278.get_width(), _278.get_height());
                int _2825 = _2824.x;
                uint4 _2839 = uint4((_278.read(uint2(int2(spvSMod(_2669, _2825), _2669 / _2825)), 0) * 255.0) + float4(0.5));
                int _2790 = in.m_660 + 7;
                int2 _2871 = int2(_278.get_width(), _278.get_height());
                int _2872 = _2871.x;
                uint4 _2886 = uint4((_278.read(uint2(int2(spvSMod(_2790, _2872), _2790 / _2872)), 0) * 255.0) + float4(0.5));
                int _2676 = in.m_660 + 8;
                int2 _2928 = int2(_278.get_width(), _278.get_height());
                int _2929 = _2928.x;
                uint4 _2943 = uint4((_278.read(uint2(int2(spvSMod(_2676, _2929), _2676 / _2929)), 0) * 255.0) + float4(0.5));
                int _2894 = in.m_660 + 9;
                int2 _2975 = int2(_278.get_width(), _278.get_height());
                int _2976 = _2975.x;
                uint4 _2990 = uint4((_278.read(uint2(int2(spvSMod(_2894, _2976), _2894 / _2976)), 0) * 255.0) + float4(0.5));
                float2 _2678 = ((float2(as_type<float>(((_2735.x | (_2735.y << 8u)) | (_2735.z << 16u)) | (_2735.w << 24u)), as_type<float>(((_2782.x | (_2782.y << 8u)) | (_2782.z << 16u)) | (_2782.w << 24u))) * in.m_491.x) + (float2(as_type<float>(((_2839.x | (_2839.y << 8u)) | (_2839.z << 16u)) | (_2839.w << 24u)), as_type<float>(((_2886.x | (_2886.y << 8u)) | (_2886.z << 16u)) | (_2886.w << 24u))) * in.m_491.y)) + float2(as_type<float>(((_2943.x | (_2943.y << 8u)) | (_2943.z << 16u)) | (_2943.w << 24u)), as_type<float>(((_2990.x | (_2990.y << 8u)) | (_2990.z << 16u)) | (_2990.w << 24u)));
                bool _1610 = all(_2678 >= _2449.xy);
                bool _1618;
                if (_1610)
                {
                    _1618 = all(_2678 < _2449.zw);
                }
                else
                {
                    _1618 = _1610;
                }
                if (_1618)
                {
                    int _1623 = _1586 + 1;
                    int2 _3004 = int2(_278.get_width(), _278.get_height());
                    int _3005 = _3004.x;
                    float4 _2998 = float4(uint4((_278.read(uint2(int2(spvSMod(_1623, _3005), _1623 / _3005)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _1640 = fast::clamp(fast::min(_2678 - _2449.xy, _2449.zw - _2678) + float2(0.5), float2(0.0), float2(1.0));
                    int _1642 = in.m_660 + 3;
                    int2 _3051 = int2(_278.get_width(), _278.get_height());
                    int _3052 = _3051.x;
                    uint4 _3066 = uint4((_278.read(uint2(int2(spvSMod(_1642, _3052), _1642 / _3052)), 0) * 255.0) + float4(0.5));
                    _2998.w = _2998.w * ((as_type<float>(((_3066.x | (_3066.y << 8u)) | (_3066.z << 16u)) | (_3066.w << 24u)) * _1640.x) * _1640.y);
                    out.m_1656 = _2998;
                    break;
                }
                discard_fragment();
            }
        }
        int _1662 = in.m_660 + 10;
        if (_1567 == 2)
        {
            int _1669 = in.m_660 + 4;
            int2 _3129 = int2(_278.get_width(), _278.get_height());
            int _3130 = _3129.x;
            uint4 _3144 = uint4((_278.read(uint2(int2(spvSMod(_1669, _3130), _1669 / _3130)), 0) * 255.0) + float4(0.5));
            int _3095 = in.m_660 + 5;
            int2 _3176 = int2(_278.get_width(), _278.get_height());
            int _3177 = _3176.x;
            uint4 _3191 = uint4((_278.read(uint2(int2(spvSMod(_3095, _3177), _3095 / _3177)), 0) * 255.0) + float4(0.5));
            int _3078 = in.m_660 + 6;
            int2 _3233 = int2(_278.get_width(), _278.get_height());
            int _3234 = _3233.x;
            uint4 _3248 = uint4((_278.read(uint2(int2(spvSMod(_3078, _3234), _3078 / _3234)), 0) * 255.0) + float4(0.5));
            int _3199 = in.m_660 + 7;
            int2 _3280 = int2(_278.get_width(), _278.get_height());
            int _3281 = _3280.x;
            uint4 _3295 = uint4((_278.read(uint2(int2(spvSMod(_3199, _3281), _3199 / _3281)), 0) * 255.0) + float4(0.5));
            int _3085 = in.m_660 + 8;
            int2 _3337 = int2(_278.get_width(), _278.get_height());
            int _3338 = _3337.x;
            uint4 _3352 = uint4((_278.read(uint2(int2(spvSMod(_3085, _3338), _3085 / _3338)), 0) * 255.0) + float4(0.5));
            int _3303 = in.m_660 + 9;
            int2 _3384 = int2(_278.get_width(), _278.get_height());
            int _3385 = _3384.x;
            uint4 _3399 = uint4((_278.read(uint2(int2(spvSMod(_3303, _3385), _3303 / _3385)), 0) * 255.0) + float4(0.5));
            float2 _3087 = ((float2(as_type<float>(((_3144.x | (_3144.y << 8u)) | (_3144.z << 16u)) | (_3144.w << 24u)), as_type<float>(((_3191.x | (_3191.y << 8u)) | (_3191.z << 16u)) | (_3191.w << 24u))) * in.m_491.x) + (float2(as_type<float>(((_3248.x | (_3248.y << 8u)) | (_3248.z << 16u)) | (_3248.w << 24u)), as_type<float>(((_3295.x | (_3295.y << 8u)) | (_3295.z << 16u)) | (_3295.w << 24u))) * in.m_491.y)) + float2(as_type<float>(((_3352.x | (_3352.y << 8u)) | (_3352.z << 16u)) | (_3352.w << 24u)), as_type<float>(((_3399.x | (_3399.y << 8u)) | (_3399.z << 16u)) | (_3399.w << 24u)));
            int2 _3455 = int2(_278.get_width(), _278.get_height());
            int _3456 = _3455.x;
            uint4 _3470 = uint4((_278.read(uint2(int2(spvSMod(_1662, _3456), _1662 / _3456)), 0) * 255.0) + float4(0.5));
            int _3421 = in.m_660 + 11;
            int2 _3502 = int2(_278.get_width(), _278.get_height());
            int _3503 = _3502.x;
            uint4 _3517 = uint4((_278.read(uint2(int2(spvSMod(_3421, _3503), _3421 / _3503)), 0) * 255.0) + float4(0.5));
            int _3407 = in.m_660 + 12;
            int2 _3559 = int2(_278.get_width(), _278.get_height());
            int _3560 = _3559.x;
            uint4 _3574 = uint4((_278.read(uint2(int2(spvSMod(_3407, _3560), _3407 / _3560)), 0) * 255.0) + float4(0.5));
            int _3525 = in.m_660 + 13;
            int2 _3606 = int2(_278.get_width(), _278.get_height());
            int _3607 = _3606.x;
            uint4 _3621 = uint4((_278.read(uint2(int2(spvSMod(_3525, _3607), _3525 / _3607)), 0) * 255.0) + float4(0.5));
            float4 _3413 = float4(as_type<float>(((_3470.x | (_3470.y << 8u)) | (_3470.z << 16u)) | (_3470.w << 24u)), as_type<float>(((_3517.x | (_3517.y << 8u)) | (_3517.z << 16u)) | (_3517.w << 24u)), as_type<float>(((_3574.x | (_3574.y << 8u)) | (_3574.z << 16u)) | (_3574.w << 24u)), as_type<float>(((_3621.x | (_3621.y << 8u)) | (_3621.z << 16u)) | (_3621.w << 24u)));
            int _1680 = in.m_660 + 14;
            int2 _3677 = int2(_278.get_width(), _278.get_height());
            int _3678 = _3677.x;
            uint4 _3692 = uint4((_278.read(uint2(int2(spvSMod(_1680, _3678), _1680 / _3678)), 0) * 255.0) + float4(0.5));
            float _3651 = as_type<float>(((_3692.x | (_3692.y << 8u)) | (_3692.z << 16u)) | (_3692.w << 24u));
            int _3643 = in.m_660 + 15;
            int2 _3724 = int2(_278.get_width(), _278.get_height());
            int _3725 = _3724.x;
            uint4 _3739 = uint4((_278.read(uint2(int2(spvSMod(_3643, _3725), _3643 / _3725)), 0) * 255.0) + float4(0.5));
            float _3698 = as_type<float>(((_3739.x | (_3739.y << 8u)) | (_3739.z << 16u)) | (_3739.w << 24u));
            int _3629 = in.m_660 + 16;
            int2 _3781 = int2(_278.get_width(), _278.get_height());
            int _3782 = _3781.x;
            uint4 _3796 = uint4((_278.read(uint2(int2(spvSMod(_3629, _3782), _3629 / _3782)), 0) * 255.0) + float4(0.5));
            float _3755 = as_type<float>(((_3796.x | (_3796.y << 8u)) | (_3796.z << 16u)) | (_3796.w << 24u));
            int _3747 = in.m_660 + 17;
            int2 _3828 = int2(_278.get_width(), _278.get_height());
            int _3829 = _3828.x;
            uint4 _3843 = uint4((_278.read(uint2(int2(spvSMod(_3747, _3829), _3747 / _3829)), 0) * 255.0) + float4(0.5));
            float _3802 = as_type<float>(((_3843.x | (_3843.y << 8u)) | (_3843.z << 16u)) | (_3843.w << 24u));
            int _1685 = in.m_660 + 18;
            int2 _3875 = int2(_278.get_width(), _278.get_height());
            int _3876 = _3875.x;
            uint4 _3890 = uint4((_278.read(uint2(int2(spvSMod(_1685, _3876), _1685 / _3876)), 0) * 255.0) + float4(0.5));
            float _1688 = fast::max(as_type<float>(((_3890.x | (_3890.y << 8u)) | (_3890.z << 16u)) | (_3890.w << 24u)), 0.0);
            float2 _3905 = (_3413.zw - _3413.xy) * 0.5;
            float2 _3911 = _3087 - (_3413.xy + _3905);
            float _23964;
            if (_3911.y < 0.0)
            {
                _23964 = (_3911.x < 0.0) ? _3651 : _3698;
            }
            else
            {
                _23964 = (_3911.x < 0.0) ? _3802 : _3755;
            }
            float2 _3947 = (abs(_3911) - _3905) + float2(_23964);
            float _3960 = (length(fast::max(_3947, float2(0.0))) + fast::min(fast::max(_3947.x, _3947.y), 0.0)) - _23964;
            float _1701 = -_1688;
            float4 _1705 = _3413 + float4(_1688, _1688, _1701, _1701);
            float4 _1711 = fast::max(float4(_3651, _3698, _3755, _3802) - float4(_1688), float4(0.0));
            float2 _3973 = _1705.xy;
            float2 _3975 = (_1705.zw - _3973) * 0.5;
            float2 _3981 = _3087 - (_3973 + _3975);
            float _23967;
            if (_3981.y < 0.0)
            {
                float _23966;
                if (_3981.x < 0.0)
                {
                    _23966 = _1711.x;
                }
                else
                {
                    _23966 = _1711.y;
                }
                _23967 = _23966;
            }
            else
            {
                float _23965;
                if (_3981.x < 0.0)
                {
                    _23965 = _1711.w;
                }
                else
                {
                    _23965 = _1711.z;
                }
                _23967 = _23965;
            }
            float2 _4017 = (abs(_3981) - _3975) + float2(_23967);
            float _1719 = fwidth(_3960);
            float _1720 = fast::max(_1719, 9.9999997473787516355514526367188e-05);
            float _24171 = (_1688 <= 0.0) ? 0.0 : (fast::clamp(0.5 - (_3960 / _1720), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_4017, float2(0.0))) + fast::min(fast::max(_4017.x, _4017.y), 0.0)) - _23967) / _1720), 0.0, 1.0)));
            if (_24171 <= 0.0)
            {
                discard_fragment();
            }
            float _24044;
            do
            {
                int _4042 = in.m_660 + 1;
                int2 _4103 = int2(_278.get_width(), _278.get_height());
                int _4104 = _4103.x;
                uint4 _4118 = uint4((_278.read(uint2(int2(spvSMod(_4042, _4104), _4042 / _4104)), 0) * 255.0) + float4(0.5));
                if (int(((_4118.x | (_4118.y << 8u)) | (_4118.z << 16u)) | (_4118.w << 24u)) == 0)
                {
                    _24044 = 1.0;
                    break;
                }
                float _23970;
                _23970 = 0.0;
                bool _23997;
                float _24121;
                bool _24000;
                for (int _23969 = 0; _23969 < 4; _24000 = _23997, _23970 = _24121, _23969++)
                {
                    float2 _4065 = in.m_491 + ((float2(float(_23969 & 1), float(_23969 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _4294 = int2(_278.get_width(), _278.get_height());
                        int _4295 = _4294.x;
                        uint4 _4309 = uint4((_278.read(uint2(int2(spvSMod(_4042, _4295), _4042 / _4295)), 0) * 255.0) + float4(0.5));
                        int _4147 = int(((_4309.x | (_4309.y << 8u)) | (_4309.z << 16u)) | (_4309.w << 24u));
                        bool _23987;
                        bool _23998;
                        int _23971 = _4147;
                        for (;;)
                        {
                            if (_23971 != 0)
                            {
                                int _4154 = _23971 + 2;
                                int2 _4372 = int2(_278.get_width(), _278.get_height());
                                int _4373 = _4372.x;
                                uint4 _4387 = uint4((_278.read(uint2(int2(spvSMod(_4154, _4373), _4154 / _4373)), 0) * 255.0) + float4(0.5));
                                int _4338 = _23971 + 3;
                                int2 _4419 = int2(_278.get_width(), _278.get_height());
                                int _4420 = _4419.x;
                                uint4 _4434 = uint4((_278.read(uint2(int2(spvSMod(_4338, _4420), _4338 / _4420)), 0) * 255.0) + float4(0.5));
                                int _4321 = _23971 + 4;
                                int2 _4476 = int2(_278.get_width(), _278.get_height());
                                int _4477 = _4476.x;
                                uint4 _4491 = uint4((_278.read(uint2(int2(spvSMod(_4321, _4477), _4321 / _4477)), 0) * 255.0) + float4(0.5));
                                int _4442 = _23971 + 5;
                                int2 _4523 = int2(_278.get_width(), _278.get_height());
                                int _4524 = _4523.x;
                                uint4 _4538 = uint4((_278.read(uint2(int2(spvSMod(_4442, _4524), _4442 / _4524)), 0) * 255.0) + float4(0.5));
                                int _4328 = _23971 + 6;
                                int2 _4580 = int2(_278.get_width(), _278.get_height());
                                int _4581 = _4580.x;
                                uint4 _4595 = uint4((_278.read(uint2(int2(spvSMod(_4328, _4581), _4328 / _4581)), 0) * 255.0) + float4(0.5));
                                int _4546 = _23971 + 7;
                                int2 _4627 = int2(_278.get_width(), _278.get_height());
                                int _4628 = _4627.x;
                                uint4 _4642 = uint4((_278.read(uint2(int2(spvSMod(_4546, _4628), _4546 / _4628)), 0) * 255.0) + float4(0.5));
                                float2 _4330 = ((float2(as_type<float>(((_4387.x | (_4387.y << 8u)) | (_4387.z << 16u)) | (_4387.w << 24u)), as_type<float>(((_4434.x | (_4434.y << 8u)) | (_4434.z << 16u)) | (_4434.w << 24u))) * _4065.x) + (float2(as_type<float>(((_4491.x | (_4491.y << 8u)) | (_4491.z << 16u)) | (_4491.w << 24u)), as_type<float>(((_4538.x | (_4538.y << 8u)) | (_4538.z << 16u)) | (_4538.w << 24u))) * _4065.y)) + float2(as_type<float>(((_4595.x | (_4595.y << 8u)) | (_4595.z << 16u)) | (_4595.w << 24u)), as_type<float>(((_4642.x | (_4642.y << 8u)) | (_4642.z << 16u)) | (_4642.w << 24u)));
                                int _4158 = _23971 + 1;
                                int2 _4668 = int2(_278.get_width(), _278.get_height());
                                int _4669 = _4668.x;
                                uint4 _4683 = uint4((_278.read(uint2(int2(spvSMod(_4158, _4669), _4158 / _4669)), 0) * 255.0) + float4(0.5));
                                if (int(((_4683.x | (_4683.y << 8u)) | (_4683.z << 16u)) | (_4683.w << 24u)) == 1)
                                {
                                    int _4164 = _23971 + 9;
                                    int2 _4709 = int2(_278.get_width(), _278.get_height());
                                    int _4710 = _4709.x;
                                    uint4 _4724 = uint4((_278.read(uint2(int2(spvSMod(_4164, _4710), _4164 / _4710)), 0) * 255.0) + float4(0.5));
                                    int _4166 = int(((_4724.x | (_4724.y << 8u)) | (_4724.z << 16u)) | (_4724.w << 24u));
                                    int _4168 = _23971 + 10;
                                    int _23978;
                                    _23978 = 0;
                                    int _24124;
                                    for (int _23976 = _4168; _23976 < (_4168 + (_4166 * 4)); _23978 = _24124, _23976 += 4)
                                    {
                                        int2 _4780 = int2(_278.get_width(), _278.get_height());
                                        int _4781 = _4780.x;
                                        uint4 _4795 = uint4((_278.read(uint2(int2(spvSMod(_23976, _4781), _23976 / _4781)), 0) * 255.0) + float4(0.5));
                                        float _4754 = as_type<float>(((_4795.x | (_4795.y << 8u)) | (_4795.z << 16u)) | (_4795.w << 24u));
                                        int _4746 = _23976 + 1;
                                        int2 _4827 = int2(_278.get_width(), _278.get_height());
                                        int _4828 = _4827.x;
                                        uint4 _4842 = uint4((_278.read(uint2(int2(spvSMod(_4746, _4828), _4746 / _4828)), 0) * 255.0) + float4(0.5));
                                        float _4801 = as_type<float>(((_4842.x | (_4842.y << 8u)) | (_4842.z << 16u)) | (_4842.w << 24u));
                                        int _4732 = _23976 + 2;
                                        int2 _4884 = int2(_278.get_width(), _278.get_height());
                                        int _4885 = _4884.x;
                                        uint4 _4899 = uint4((_278.read(uint2(int2(spvSMod(_4732, _4885), _4732 / _4885)), 0) * 255.0) + float4(0.5));
                                        int _4850 = _23976 + 3;
                                        int2 _4931 = int2(_278.get_width(), _278.get_height());
                                        int _4932 = _4931.x;
                                        uint4 _4946 = uint4((_278.read(uint2(int2(spvSMod(_4850, _4932), _4850 / _4932)), 0) * 255.0) + float4(0.5));
                                        float _4905 = as_type<float>(((_4946.x | (_4946.y << 8u)) | (_4946.z << 16u)) | (_4946.w << 24u));
                                        bool _4191 = (_4801 <= _4330.y) != (_4905 <= _4330.y);
                                        bool _4217;
                                        if (_4191)
                                        {
                                            _4217 = (_4754 + (((_4330.y - _4801) * (as_type<float>(((_4899.x | (_4899.y << 8u)) | (_4899.z << 16u)) | (_4899.w << 24u)) - _4754)) / (_4905 - _4801))) > _4330.x;
                                        }
                                        else
                                        {
                                            _4217 = _4191;
                                        }
                                        if (_4217)
                                        {
                                            _24124 = _23978 + ((_4905 > _4801) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _24124 = _23978;
                                        }
                                    }
                                    int _4233 = _23971 + 8;
                                    int2 _4972 = int2(_278.get_width(), _278.get_height());
                                    int _4973 = _4972.x;
                                    uint4 _4987 = uint4((_278.read(uint2(int2(spvSMod(_4233, _4973), _4233 / _4973)), 0) * 255.0) + float4(0.5));
                                    bool _23979;
                                    if ((((_4987.x | (_4987.y << 8u)) | (_4987.z << 16u)) | (_4987.w << 24u)) == 0u)
                                    {
                                        _23979 = _23978 == 0;
                                    }
                                    else
                                    {
                                        _23979 = (_23978 & 1) == 0;
                                    }
                                    if (_23979)
                                    {
                                        _23998 = false;
                                        _23987 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _4249 = _23971 + 8;
                                    int2 _5043 = int2(_278.get_width(), _278.get_height());
                                    int _5044 = _5043.x;
                                    uint4 _5058 = uint4((_278.read(uint2(int2(spvSMod(_4249, _5044), _4249 / _5044)), 0) * 255.0) + float4(0.5));
                                    int _5009 = _23971 + 9;
                                    int2 _5090 = int2(_278.get_width(), _278.get_height());
                                    int _5091 = _5090.x;
                                    uint4 _5105 = uint4((_278.read(uint2(int2(spvSMod(_5009, _5091), _5009 / _5091)), 0) * 255.0) + float4(0.5));
                                    int _4995 = _23971 + 10;
                                    int2 _5147 = int2(_278.get_width(), _278.get_height());
                                    int _5148 = _5147.x;
                                    uint4 _5162 = uint4((_278.read(uint2(int2(spvSMod(_4995, _5148), _4995 / _5148)), 0) * 255.0) + float4(0.5));
                                    int _5113 = _23971 + 11;
                                    int2 _5194 = int2(_278.get_width(), _278.get_height());
                                    int _5195 = _5194.x;
                                    uint4 _5209 = uint4((_278.read(uint2(int2(spvSMod(_5113, _5195), _5113 / _5195)), 0) * 255.0) + float4(0.5));
                                    float4 _5001 = float4(as_type<float>(((_5058.x | (_5058.y << 8u)) | (_5058.z << 16u)) | (_5058.w << 24u)), as_type<float>(((_5105.x | (_5105.y << 8u)) | (_5105.z << 16u)) | (_5105.w << 24u)), as_type<float>(((_5162.x | (_5162.y << 8u)) | (_5162.z << 16u)) | (_5162.w << 24u)), as_type<float>(((_5209.x | (_5209.y << 8u)) | (_5209.z << 16u)) | (_5209.w << 24u)));
                                    int _4252 = _23971 + 12;
                                    int2 _5265 = int2(_278.get_width(), _278.get_height());
                                    int _5266 = _5265.x;
                                    uint4 _5280 = uint4((_278.read(uint2(int2(spvSMod(_4252, _5266), _4252 / _5266)), 0) * 255.0) + float4(0.5));
                                    int _5231 = _23971 + 13;
                                    int2 _5312 = int2(_278.get_width(), _278.get_height());
                                    int _5313 = _5312.x;
                                    uint4 _5327 = uint4((_278.read(uint2(int2(spvSMod(_5231, _5313), _5231 / _5313)), 0) * 255.0) + float4(0.5));
                                    int _5217 = _23971 + 14;
                                    int2 _5369 = int2(_278.get_width(), _278.get_height());
                                    int _5370 = _5369.x;
                                    uint4 _5384 = uint4((_278.read(uint2(int2(spvSMod(_5217, _5370), _5217 / _5370)), 0) * 255.0) + float4(0.5));
                                    int _5335 = _23971 + 15;
                                    int2 _5416 = int2(_278.get_width(), _278.get_height());
                                    int _5417 = _5416.x;
                                    uint4 _5431 = uint4((_278.read(uint2(int2(spvSMod(_5335, _5417), _5335 / _5417)), 0) * 255.0) + float4(0.5));
                                    bool _23975;
                                    do
                                    {
                                        bool _5448 = any(_4330 < _5001.xy);
                                        bool _5457;
                                        if (!_5448)
                                        {
                                            _5457 = any(_4330 >= _5001.zw);
                                        }
                                        else
                                        {
                                            _5457 = _5448;
                                        }
                                        if (_5457)
                                        {
                                            _23975 = false;
                                            break;
                                        }
                                        float2 _5465 = (_5001.zw - _5001.xy) * 0.5;
                                        float2 _5471 = _4330 - (_5001.xy + _5465);
                                        float _23974;
                                        if (_5471.y < 0.0)
                                        {
                                            _23974 = (_5471.x < 0.0) ? as_type<float>(((_5280.x | (_5280.y << 8u)) | (_5280.z << 16u)) | (_5280.w << 24u)) : as_type<float>(((_5327.x | (_5327.y << 8u)) | (_5327.z << 16u)) | (_5327.w << 24u));
                                        }
                                        else
                                        {
                                            _23974 = (_5471.x < 0.0) ? as_type<float>(((_5431.x | (_5431.y << 8u)) | (_5431.z << 16u)) | (_5431.w << 24u)) : as_type<float>(((_5384.x | (_5384.y << 8u)) | (_5384.z << 16u)) | (_5384.w << 24u));
                                        }
                                        float2 _5509 = fast::max((abs(_5471) - _5465) + float2(_23974), float2(0.0));
                                        _23975 = dot(_5509, _5509) <= (_23974 * _23974);
                                        break;
                                    } while(false);
                                    if (!_23975)
                                    {
                                        _23998 = false;
                                        _23987 = true;
                                        break;
                                    }
                                }
                                int2 _5544 = int2(_278.get_width(), _278.get_height());
                                int _5545 = _5544.x;
                                uint4 _5559 = uint4((_278.read(uint2(int2(spvSMod(_23971, _5545), _23971 / _5545)), 0) * 255.0) + float4(0.5));
                                _23971 = int(((_5559.x | (_5559.y << 8u)) | (_5559.z << 16u)) | (_5559.w << 24u));
                                continue;
                            }
                            else
                            {
                                _23998 = _24000;
                                _23987 = false;
                                break;
                            }
                        }
                        if (_23987)
                        {
                            _23997 = _23998;
                            break;
                        }
                        _23997 = true;
                        break;
                    } while(false);
                    if (_23997)
                    {
                        _24121 = _23970 + 0.25;
                    }
                    else
                    {
                        _24121 = _23970;
                    }
                }
                _24044 = _23970;
                break;
            } while(false);
            float _1747 = fast::min(_24171, _24044);
            if (_1747 <= 0.0)
            {
                discard_fragment();
            }
            int _1755 = in.m_660 + 2;
            int2 _5585 = int2(_278.get_width(), _278.get_height());
            int _5586 = _5585.x;
            uint4 _5600 = uint4((_278.read(uint2(int2(spvSMod(_1755, _5586), _1755 / _5586)), 0) * 255.0) + float4(0.5));
            int _1758 = int(((_5600.x | (_5600.y << 8u)) | (_5600.z << 16u)) | (_5600.w << 24u));
            float4 _24056;
            do
            {
                int2 _5802 = int2(_278.get_width(), _278.get_height());
                int _5803 = _5802.x;
                uint4 _5817 = uint4((_278.read(uint2(int2(spvSMod(_1758, _5803), _1758 / _5803)), 0) * 255.0) + float4(0.5));
                int _5632 = int(((_5817.x | (_5817.y << 8u)) | (_5817.z << 16u)) | (_5817.w << 24u));
                if (_5632 == 0)
                {
                    int _5637 = _1758 + 1;
                    int2 _5831 = int2(_278.get_width(), _278.get_height());
                    int _5832 = _5831.x;
                    _24056 = float4(uint4((_278.read(uint2(int2(spvSMod(_5637, _5832), _5637 / _5832)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _5642 = _1758 + 1;
                int2 _5888 = int2(_278.get_width(), _278.get_height());
                int _5889 = _5888.x;
                uint4 _5903 = uint4((_278.read(uint2(int2(spvSMod(_5642, _5889), _5642 / _5889)), 0) * 255.0) + float4(0.5));
                int _5854 = _1758 + 2;
                int2 _5935 = int2(_278.get_width(), _278.get_height());
                int _5936 = _5935.x;
                uint4 _5950 = uint4((_278.read(uint2(int2(spvSMod(_5854, _5936), _5854 / _5936)), 0) * 255.0) + float4(0.5));
                float2 _5644 = in.m_491 - float2(as_type<float>(((_5903.x | (_5903.y << 8u)) | (_5903.z << 16u)) | (_5903.w << 24u)), as_type<float>(((_5950.x | (_5950.y << 8u)) | (_5950.z << 16u)) | (_5950.w << 24u)));
                int _5646 = _1758 + 3;
                int2 _5992 = int2(_278.get_width(), _278.get_height());
                int _5993 = _5992.x;
                uint4 _6007 = uint4((_278.read(uint2(int2(spvSMod(_5646, _5993), _5646 / _5993)), 0) * 255.0) + float4(0.5));
                float _5966 = as_type<float>(((_6007.x | (_6007.y << 8u)) | (_6007.z << 16u)) | (_6007.w << 24u));
                int _5958 = _1758 + 4;
                int2 _6039 = int2(_278.get_width(), _278.get_height());
                int _6040 = _6039.x;
                uint4 _6054 = uint4((_278.read(uint2(int2(spvSMod(_5958, _6040), _5958 / _6040)), 0) * 255.0) + float4(0.5));
                float _24045;
                if (_5632 == 1)
                {
                    _24045 = dot(_5644, float2(_5966, as_type<float>(((_6054.x | (_6054.y << 8u)) | (_6054.z << 16u)) | (_6054.w << 24u))));
                }
                else
                {
                    float _24046;
                    if (_5632 == 2)
                    {
                        _24046 = length(_5644) * _5966;
                    }
                    else
                    {
                        _24046 = fract(((precise::atan2(_5644.y, _5644.x) * 0.15915493667125701904296875) + 0.5) - _5966);
                    }
                    _24045 = _24046;
                }
                int _5678 = _1758 + 5;
                int2 _6080 = int2(_278.get_width(), _278.get_height());
                int _6081 = _6080.x;
                uint4 _6095 = uint4((_278.read(uint2(int2(spvSMod(_5678, _6081), _5678 / _6081)), 0) * 255.0) + float4(0.5));
                int _5680 = int(((_6095.x | (_6095.y << 8u)) | (_6095.z << 16u)) | (_6095.w << 24u));
                float _24047;
                if (_5680 == 1)
                {
                    _24047 = fract(_24045);
                }
                else
                {
                    _24047 = _24045;
                }
                float _24048;
                if (_5680 == 2)
                {
                    _24048 = 1.0 - abs(mod(_24047, 2.0) - 1.0);
                }
                else
                {
                    _24048 = _24047;
                }
                int _5697 = _1758 + 6;
                int2 _6121 = int2(_278.get_width(), _278.get_height());
                int _6122 = _6121.x;
                uint4 _6136 = uint4((_278.read(uint2(int2(spvSMod(_5697, _6122), _5697 / _6122)), 0) * 255.0) + float4(0.5));
                int _5699 = int(((_6136.x | (_6136.y << 8u)) | (_6136.z << 16u)) | (_6136.w << 24u));
                int _5701 = _1758 + 7;
                if (_5699 == 0)
                {
                    _24056 = float4(0.0);
                    break;
                }
                if ((_5699 == 1) || (_24048 <= 0.0))
                {
                    int _5713 = _1758 + 8;
                    int2 _6150 = int2(_278.get_width(), _278.get_height());
                    int _6151 = _6150.x;
                    _24056 = float4(uint4((_278.read(uint2(int2(spvSMod(_5713, _6151), _5713 / _6151)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_24048 >= 1.0)
                {
                    int _5723 = (_5701 + (2 * _5699)) - 1;
                    int2 _6179 = int2(_278.get_width(), _278.get_height());
                    int _6180 = _6179.x;
                    _24056 = float4(uint4((_278.read(uint2(int2(spvSMod(_5723, _6180), _5723 / _6180)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _24051;
                _24051 = _5701;
                int _24049 = 1;
                for (;;)
                {
                    bool _5731 = _24049 < (_5699 - 1);
                    bool _5739;
                    if (_5731)
                    {
                        int _5735 = _24051 + 2;
                        int2 _6226 = int2(_278.get_width(), _278.get_height());
                        int _6227 = _6226.x;
                        uint4 _6241 = uint4((_278.read(uint2(int2(spvSMod(_5735, _6227), _5735 / _6227)), 0) * 255.0) + float4(0.5));
                        _5739 = _24048 > as_type<float>(((_6241.x | (_6241.y << 8u)) | (_6241.z << 16u)) | (_6241.w << 24u));
                    }
                    else
                    {
                        _5739 = _5731;
                    }
                    if (_5739)
                    {
                        _24051 += 2;
                        _24049++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _6273 = int2(_278.get_width(), _278.get_height());
                int _6274 = _6273.x;
                uint4 _6288 = uint4((_278.read(uint2(int2(spvSMod(_24051, _6274), _24051 / _6274)), 0) * 255.0) + float4(0.5));
                float _6247 = as_type<float>(((_6288.x | (_6288.y << 8u)) | (_6288.z << 16u)) | (_6288.w << 24u));
                int _5750 = _24051 + 2;
                int2 _6320 = int2(_278.get_width(), _278.get_height());
                int _6321 = _6320.x;
                uint4 _6335 = uint4((_278.read(uint2(int2(spvSMod(_5750, _6321), _5750 / _6321)), 0) * 255.0) + float4(0.5));
                float _6294 = as_type<float>(((_6335.x | (_6335.y << 8u)) | (_6335.z << 16u)) | (_6335.w << 24u));
                int _5753 = _24051 + 1;
                int2 _6349 = int2(_278.get_width(), _278.get_height());
                int _6350 = _6349.x;
                int _5756 = _24051 + 3;
                int2 _6378 = int2(_278.get_width(), _278.get_height());
                int _6379 = _6378.x;
                float _24054;
                if (_6294 > _6247)
                {
                    _24054 = fast::clamp((_24048 - _6247) / (_6294 - _6247), 0.0, 1.0);
                }
                else
                {
                    _24054 = 0.0;
                }
                _24056 = mix(float4(uint4((_278.read(uint2(int2(spvSMod(_5753, _6350), _5753 / _6350)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_278.read(uint2(int2(spvSMod(_5756, _6379), _5756 / _6379)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_24054));
                break;
            } while(false);
            int _1766 = in.m_660 + 3;
            int2 _6425 = int2(_278.get_width(), _278.get_height());
            int _6426 = _6425.x;
            uint4 _6440 = uint4((_278.read(uint2(int2(spvSMod(_1766, _6426), _1766 / _6426)), 0) * 255.0) + float4(0.5));
            out.m_1656 = float4(_24056.xyz, (_24056.w * as_type<float>(((_6440.x | (_6440.y << 8u)) | (_6440.z << 16u)) | (_6440.w << 24u))) * _1747);
            break;
        }
        if (_1569 || (_1567 == 1))
        {
            int _1786 = in.m_660 + 4;
            int2 _6503 = int2(_278.get_width(), _278.get_height());
            int _6504 = _6503.x;
            uint4 _6518 = uint4((_278.read(uint2(int2(spvSMod(_1786, _6504), _1786 / _6504)), 0) * 255.0) + float4(0.5));
            int _6469 = in.m_660 + 5;
            int2 _6550 = int2(_278.get_width(), _278.get_height());
            int _6551 = _6550.x;
            uint4 _6565 = uint4((_278.read(uint2(int2(spvSMod(_6469, _6551), _6469 / _6551)), 0) * 255.0) + float4(0.5));
            int _6452 = in.m_660 + 6;
            int2 _6607 = int2(_278.get_width(), _278.get_height());
            int _6608 = _6607.x;
            uint4 _6622 = uint4((_278.read(uint2(int2(spvSMod(_6452, _6608), _6452 / _6608)), 0) * 255.0) + float4(0.5));
            int _6573 = in.m_660 + 7;
            int2 _6654 = int2(_278.get_width(), _278.get_height());
            int _6655 = _6654.x;
            uint4 _6669 = uint4((_278.read(uint2(int2(spvSMod(_6573, _6655), _6573 / _6655)), 0) * 255.0) + float4(0.5));
            int _6459 = in.m_660 + 8;
            int2 _6711 = int2(_278.get_width(), _278.get_height());
            int _6712 = _6711.x;
            uint4 _6726 = uint4((_278.read(uint2(int2(spvSMod(_6459, _6712), _6459 / _6712)), 0) * 255.0) + float4(0.5));
            int _6677 = in.m_660 + 9;
            int2 _6758 = int2(_278.get_width(), _278.get_height());
            int _6759 = _6758.x;
            uint4 _6773 = uint4((_278.read(uint2(int2(spvSMod(_6677, _6759), _6677 / _6759)), 0) * 255.0) + float4(0.5));
            float2 _6461 = ((float2(as_type<float>(((_6518.x | (_6518.y << 8u)) | (_6518.z << 16u)) | (_6518.w << 24u)), as_type<float>(((_6565.x | (_6565.y << 8u)) | (_6565.z << 16u)) | (_6565.w << 24u))) * in.m_491.x) + (float2(as_type<float>(((_6622.x | (_6622.y << 8u)) | (_6622.z << 16u)) | (_6622.w << 24u)), as_type<float>(((_6669.x | (_6669.y << 8u)) | (_6669.z << 16u)) | (_6669.w << 24u))) * in.m_491.y)) + float2(as_type<float>(((_6726.x | (_6726.y << 8u)) | (_6726.z << 16u)) | (_6726.w << 24u)), as_type<float>(((_6773.x | (_6773.y << 8u)) | (_6773.z << 16u)) | (_6773.w << 24u)));
            int2 _6829 = int2(_278.get_width(), _278.get_height());
            int _6830 = _6829.x;
            uint4 _6844 = uint4((_278.read(uint2(int2(spvSMod(_1662, _6830), _1662 / _6830)), 0) * 255.0) + float4(0.5));
            int _6795 = in.m_660 + 11;
            int2 _6876 = int2(_278.get_width(), _278.get_height());
            int _6877 = _6876.x;
            uint4 _6891 = uint4((_278.read(uint2(int2(spvSMod(_6795, _6877), _6795 / _6877)), 0) * 255.0) + float4(0.5));
            int _6781 = in.m_660 + 12;
            int2 _6933 = int2(_278.get_width(), _278.get_height());
            int _6934 = _6933.x;
            uint4 _6948 = uint4((_278.read(uint2(int2(spvSMod(_6781, _6934), _6781 / _6934)), 0) * 255.0) + float4(0.5));
            int _6899 = in.m_660 + 13;
            int2 _6980 = int2(_278.get_width(), _278.get_height());
            int _6981 = _6980.x;
            uint4 _6995 = uint4((_278.read(uint2(int2(spvSMod(_6899, _6981), _6899 / _6981)), 0) * 255.0) + float4(0.5));
            float4 _6787 = float4(as_type<float>(((_6844.x | (_6844.y << 8u)) | (_6844.z << 16u)) | (_6844.w << 24u)), as_type<float>(((_6891.x | (_6891.y << 8u)) | (_6891.z << 16u)) | (_6891.w << 24u)), as_type<float>(((_6948.x | (_6948.y << 8u)) | (_6948.z << 16u)) | (_6948.w << 24u)), as_type<float>(((_6995.x | (_6995.y << 8u)) | (_6995.z << 16u)) | (_6995.w << 24u)));
            float _23868;
            if (_1569)
            {
                float2 _1802 = fast::max(fwidth(_6461), float2(9.9999997473787516355514526367188e-05));
                float2 _1812 = fast::min(_6461 - _6787.xy, _6787.zw - _6461);
                _23868 = fast::clamp((_1812.x / _1802.x) + 0.5, 0.0, 1.0) * fast::clamp((_1812.y / _1802.y) + 0.5, 0.0, 1.0);
            }
            else
            {
                int _1832 = in.m_660 + 14;
                int2 _7051 = int2(_278.get_width(), _278.get_height());
                int _7052 = _7051.x;
                uint4 _7066 = uint4((_278.read(uint2(int2(spvSMod(_1832, _7052), _1832 / _7052)), 0) * 255.0) + float4(0.5));
                int _7017 = in.m_660 + 15;
                int2 _7098 = int2(_278.get_width(), _278.get_height());
                int _7099 = _7098.x;
                uint4 _7113 = uint4((_278.read(uint2(int2(spvSMod(_7017, _7099), _7017 / _7099)), 0) * 255.0) + float4(0.5));
                int _7003 = in.m_660 + 16;
                int2 _7155 = int2(_278.get_width(), _278.get_height());
                int _7156 = _7155.x;
                uint4 _7170 = uint4((_278.read(uint2(int2(spvSMod(_7003, _7156), _7003 / _7156)), 0) * 255.0) + float4(0.5));
                int _7121 = in.m_660 + 17;
                int2 _7202 = int2(_278.get_width(), _278.get_height());
                int _7203 = _7202.x;
                uint4 _7217 = uint4((_278.read(uint2(int2(spvSMod(_7121, _7203), _7121 / _7203)), 0) * 255.0) + float4(0.5));
                float2 _7232 = (_6787.zw - _6787.xy) * 0.5;
                float2 _7238 = _6461 - (_6787.xy + _7232);
                float _23867;
                if (_7238.y < 0.0)
                {
                    _23867 = (_7238.x < 0.0) ? as_type<float>(((_7066.x | (_7066.y << 8u)) | (_7066.z << 16u)) | (_7066.w << 24u)) : as_type<float>(((_7113.x | (_7113.y << 8u)) | (_7113.z << 16u)) | (_7113.w << 24u));
                }
                else
                {
                    _23867 = (_7238.x < 0.0) ? as_type<float>(((_7217.x | (_7217.y << 8u)) | (_7217.z << 16u)) | (_7217.w << 24u)) : as_type<float>(((_7170.x | (_7170.y << 8u)) | (_7170.z << 16u)) | (_7170.w << 24u));
                }
                float2 _7274 = (abs(_7238) - _7232) + float2(_23867);
                float _7287 = (length(fast::max(_7274, float2(0.0))) + fast::min(fast::max(_7274.x, _7274.y), 0.0)) - _23867;
                _23868 = fast::clamp(0.5 - (_7287 / fast::max(fwidth(_7287), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
            }
            if (_23868 <= 0.0)
            {
                discard_fragment();
            }
            float _23941;
            do
            {
                int _7299 = in.m_660 + 1;
                int2 _7360 = int2(_278.get_width(), _278.get_height());
                int _7361 = _7360.x;
                uint4 _7375 = uint4((_278.read(uint2(int2(spvSMod(_7299, _7361), _7299 / _7361)), 0) * 255.0) + float4(0.5));
                if (int(((_7375.x | (_7375.y << 8u)) | (_7375.z << 16u)) | (_7375.w << 24u)) == 0)
                {
                    _23941 = 1.0;
                    break;
                }
                float _23870;
                _23870 = 0.0;
                bool _23897;
                float _24108;
                bool _23900;
                for (int _23869 = 0; _23869 < 4; _23900 = _23897, _23870 = _24108, _23869++)
                {
                    float2 _7322 = in.m_491 + ((float2(float(_23869 & 1), float(_23869 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _7551 = int2(_278.get_width(), _278.get_height());
                        int _7552 = _7551.x;
                        uint4 _7566 = uint4((_278.read(uint2(int2(spvSMod(_7299, _7552), _7299 / _7552)), 0) * 255.0) + float4(0.5));
                        int _7404 = int(((_7566.x | (_7566.y << 8u)) | (_7566.z << 16u)) | (_7566.w << 24u));
                        bool _23887;
                        bool _23898;
                        int _23871 = _7404;
                        for (;;)
                        {
                            if (_23871 != 0)
                            {
                                int _7411 = _23871 + 2;
                                int2 _7629 = int2(_278.get_width(), _278.get_height());
                                int _7630 = _7629.x;
                                uint4 _7644 = uint4((_278.read(uint2(int2(spvSMod(_7411, _7630), _7411 / _7630)), 0) * 255.0) + float4(0.5));
                                int _7595 = _23871 + 3;
                                int2 _7676 = int2(_278.get_width(), _278.get_height());
                                int _7677 = _7676.x;
                                uint4 _7691 = uint4((_278.read(uint2(int2(spvSMod(_7595, _7677), _7595 / _7677)), 0) * 255.0) + float4(0.5));
                                int _7578 = _23871 + 4;
                                int2 _7733 = int2(_278.get_width(), _278.get_height());
                                int _7734 = _7733.x;
                                uint4 _7748 = uint4((_278.read(uint2(int2(spvSMod(_7578, _7734), _7578 / _7734)), 0) * 255.0) + float4(0.5));
                                int _7699 = _23871 + 5;
                                int2 _7780 = int2(_278.get_width(), _278.get_height());
                                int _7781 = _7780.x;
                                uint4 _7795 = uint4((_278.read(uint2(int2(spvSMod(_7699, _7781), _7699 / _7781)), 0) * 255.0) + float4(0.5));
                                int _7585 = _23871 + 6;
                                int2 _7837 = int2(_278.get_width(), _278.get_height());
                                int _7838 = _7837.x;
                                uint4 _7852 = uint4((_278.read(uint2(int2(spvSMod(_7585, _7838), _7585 / _7838)), 0) * 255.0) + float4(0.5));
                                int _7803 = _23871 + 7;
                                int2 _7884 = int2(_278.get_width(), _278.get_height());
                                int _7885 = _7884.x;
                                uint4 _7899 = uint4((_278.read(uint2(int2(spvSMod(_7803, _7885), _7803 / _7885)), 0) * 255.0) + float4(0.5));
                                float2 _7587 = ((float2(as_type<float>(((_7644.x | (_7644.y << 8u)) | (_7644.z << 16u)) | (_7644.w << 24u)), as_type<float>(((_7691.x | (_7691.y << 8u)) | (_7691.z << 16u)) | (_7691.w << 24u))) * _7322.x) + (float2(as_type<float>(((_7748.x | (_7748.y << 8u)) | (_7748.z << 16u)) | (_7748.w << 24u)), as_type<float>(((_7795.x | (_7795.y << 8u)) | (_7795.z << 16u)) | (_7795.w << 24u))) * _7322.y)) + float2(as_type<float>(((_7852.x | (_7852.y << 8u)) | (_7852.z << 16u)) | (_7852.w << 24u)), as_type<float>(((_7899.x | (_7899.y << 8u)) | (_7899.z << 16u)) | (_7899.w << 24u)));
                                int _7415 = _23871 + 1;
                                int2 _7925 = int2(_278.get_width(), _278.get_height());
                                int _7926 = _7925.x;
                                uint4 _7940 = uint4((_278.read(uint2(int2(spvSMod(_7415, _7926), _7415 / _7926)), 0) * 255.0) + float4(0.5));
                                if (int(((_7940.x | (_7940.y << 8u)) | (_7940.z << 16u)) | (_7940.w << 24u)) == 1)
                                {
                                    int _7421 = _23871 + 9;
                                    int2 _7966 = int2(_278.get_width(), _278.get_height());
                                    int _7967 = _7966.x;
                                    uint4 _7981 = uint4((_278.read(uint2(int2(spvSMod(_7421, _7967), _7421 / _7967)), 0) * 255.0) + float4(0.5));
                                    int _7423 = int(((_7981.x | (_7981.y << 8u)) | (_7981.z << 16u)) | (_7981.w << 24u));
                                    int _7425 = _23871 + 10;
                                    int _23878;
                                    _23878 = 0;
                                    int _24111;
                                    for (int _23876 = _7425; _23876 < (_7425 + (_7423 * 4)); _23878 = _24111, _23876 += 4)
                                    {
                                        int2 _8037 = int2(_278.get_width(), _278.get_height());
                                        int _8038 = _8037.x;
                                        uint4 _8052 = uint4((_278.read(uint2(int2(spvSMod(_23876, _8038), _23876 / _8038)), 0) * 255.0) + float4(0.5));
                                        float _8011 = as_type<float>(((_8052.x | (_8052.y << 8u)) | (_8052.z << 16u)) | (_8052.w << 24u));
                                        int _8003 = _23876 + 1;
                                        int2 _8084 = int2(_278.get_width(), _278.get_height());
                                        int _8085 = _8084.x;
                                        uint4 _8099 = uint4((_278.read(uint2(int2(spvSMod(_8003, _8085), _8003 / _8085)), 0) * 255.0) + float4(0.5));
                                        float _8058 = as_type<float>(((_8099.x | (_8099.y << 8u)) | (_8099.z << 16u)) | (_8099.w << 24u));
                                        int _7989 = _23876 + 2;
                                        int2 _8141 = int2(_278.get_width(), _278.get_height());
                                        int _8142 = _8141.x;
                                        uint4 _8156 = uint4((_278.read(uint2(int2(spvSMod(_7989, _8142), _7989 / _8142)), 0) * 255.0) + float4(0.5));
                                        int _8107 = _23876 + 3;
                                        int2 _8188 = int2(_278.get_width(), _278.get_height());
                                        int _8189 = _8188.x;
                                        uint4 _8203 = uint4((_278.read(uint2(int2(spvSMod(_8107, _8189), _8107 / _8189)), 0) * 255.0) + float4(0.5));
                                        float _8162 = as_type<float>(((_8203.x | (_8203.y << 8u)) | (_8203.z << 16u)) | (_8203.w << 24u));
                                        bool _7448 = (_8058 <= _7587.y) != (_8162 <= _7587.y);
                                        bool _7474;
                                        if (_7448)
                                        {
                                            _7474 = (_8011 + (((_7587.y - _8058) * (as_type<float>(((_8156.x | (_8156.y << 8u)) | (_8156.z << 16u)) | (_8156.w << 24u)) - _8011)) / (_8162 - _8058))) > _7587.x;
                                        }
                                        else
                                        {
                                            _7474 = _7448;
                                        }
                                        if (_7474)
                                        {
                                            _24111 = _23878 + ((_8162 > _8058) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _24111 = _23878;
                                        }
                                    }
                                    int _7490 = _23871 + 8;
                                    int2 _8229 = int2(_278.get_width(), _278.get_height());
                                    int _8230 = _8229.x;
                                    uint4 _8244 = uint4((_278.read(uint2(int2(spvSMod(_7490, _8230), _7490 / _8230)), 0) * 255.0) + float4(0.5));
                                    bool _23879;
                                    if ((((_8244.x | (_8244.y << 8u)) | (_8244.z << 16u)) | (_8244.w << 24u)) == 0u)
                                    {
                                        _23879 = _23878 == 0;
                                    }
                                    else
                                    {
                                        _23879 = (_23878 & 1) == 0;
                                    }
                                    if (_23879)
                                    {
                                        _23898 = false;
                                        _23887 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _7506 = _23871 + 8;
                                    int2 _8300 = int2(_278.get_width(), _278.get_height());
                                    int _8301 = _8300.x;
                                    uint4 _8315 = uint4((_278.read(uint2(int2(spvSMod(_7506, _8301), _7506 / _8301)), 0) * 255.0) + float4(0.5));
                                    int _8266 = _23871 + 9;
                                    int2 _8347 = int2(_278.get_width(), _278.get_height());
                                    int _8348 = _8347.x;
                                    uint4 _8362 = uint4((_278.read(uint2(int2(spvSMod(_8266, _8348), _8266 / _8348)), 0) * 255.0) + float4(0.5));
                                    int _8252 = _23871 + 10;
                                    int2 _8404 = int2(_278.get_width(), _278.get_height());
                                    int _8405 = _8404.x;
                                    uint4 _8419 = uint4((_278.read(uint2(int2(spvSMod(_8252, _8405), _8252 / _8405)), 0) * 255.0) + float4(0.5));
                                    int _8370 = _23871 + 11;
                                    int2 _8451 = int2(_278.get_width(), _278.get_height());
                                    int _8452 = _8451.x;
                                    uint4 _8466 = uint4((_278.read(uint2(int2(spvSMod(_8370, _8452), _8370 / _8452)), 0) * 255.0) + float4(0.5));
                                    float4 _8258 = float4(as_type<float>(((_8315.x | (_8315.y << 8u)) | (_8315.z << 16u)) | (_8315.w << 24u)), as_type<float>(((_8362.x | (_8362.y << 8u)) | (_8362.z << 16u)) | (_8362.w << 24u)), as_type<float>(((_8419.x | (_8419.y << 8u)) | (_8419.z << 16u)) | (_8419.w << 24u)), as_type<float>(((_8466.x | (_8466.y << 8u)) | (_8466.z << 16u)) | (_8466.w << 24u)));
                                    int _7509 = _23871 + 12;
                                    int2 _8522 = int2(_278.get_width(), _278.get_height());
                                    int _8523 = _8522.x;
                                    uint4 _8537 = uint4((_278.read(uint2(int2(spvSMod(_7509, _8523), _7509 / _8523)), 0) * 255.0) + float4(0.5));
                                    int _8488 = _23871 + 13;
                                    int2 _8569 = int2(_278.get_width(), _278.get_height());
                                    int _8570 = _8569.x;
                                    uint4 _8584 = uint4((_278.read(uint2(int2(spvSMod(_8488, _8570), _8488 / _8570)), 0) * 255.0) + float4(0.5));
                                    int _8474 = _23871 + 14;
                                    int2 _8626 = int2(_278.get_width(), _278.get_height());
                                    int _8627 = _8626.x;
                                    uint4 _8641 = uint4((_278.read(uint2(int2(spvSMod(_8474, _8627), _8474 / _8627)), 0) * 255.0) + float4(0.5));
                                    int _8592 = _23871 + 15;
                                    int2 _8673 = int2(_278.get_width(), _278.get_height());
                                    int _8674 = _8673.x;
                                    uint4 _8688 = uint4((_278.read(uint2(int2(spvSMod(_8592, _8674), _8592 / _8674)), 0) * 255.0) + float4(0.5));
                                    bool _23875;
                                    do
                                    {
                                        bool _8705 = any(_7587 < _8258.xy);
                                        bool _8714;
                                        if (!_8705)
                                        {
                                            _8714 = any(_7587 >= _8258.zw);
                                        }
                                        else
                                        {
                                            _8714 = _8705;
                                        }
                                        if (_8714)
                                        {
                                            _23875 = false;
                                            break;
                                        }
                                        float2 _8722 = (_8258.zw - _8258.xy) * 0.5;
                                        float2 _8728 = _7587 - (_8258.xy + _8722);
                                        float _23874;
                                        if (_8728.y < 0.0)
                                        {
                                            _23874 = (_8728.x < 0.0) ? as_type<float>(((_8537.x | (_8537.y << 8u)) | (_8537.z << 16u)) | (_8537.w << 24u)) : as_type<float>(((_8584.x | (_8584.y << 8u)) | (_8584.z << 16u)) | (_8584.w << 24u));
                                        }
                                        else
                                        {
                                            _23874 = (_8728.x < 0.0) ? as_type<float>(((_8688.x | (_8688.y << 8u)) | (_8688.z << 16u)) | (_8688.w << 24u)) : as_type<float>(((_8641.x | (_8641.y << 8u)) | (_8641.z << 16u)) | (_8641.w << 24u));
                                        }
                                        float2 _8766 = fast::max((abs(_8728) - _8722) + float2(_23874), float2(0.0));
                                        _23875 = dot(_8766, _8766) <= (_23874 * _23874);
                                        break;
                                    } while(false);
                                    if (!_23875)
                                    {
                                        _23898 = false;
                                        _23887 = true;
                                        break;
                                    }
                                }
                                int2 _8801 = int2(_278.get_width(), _278.get_height());
                                int _8802 = _8801.x;
                                uint4 _8816 = uint4((_278.read(uint2(int2(spvSMod(_23871, _8802), _23871 / _8802)), 0) * 255.0) + float4(0.5));
                                _23871 = int(((_8816.x | (_8816.y << 8u)) | (_8816.z << 16u)) | (_8816.w << 24u));
                                continue;
                            }
                            else
                            {
                                _23898 = _23900;
                                _23887 = false;
                                break;
                            }
                        }
                        if (_23887)
                        {
                            _23897 = _23898;
                            break;
                        }
                        _23897 = true;
                        break;
                    } while(false);
                    if (_23897)
                    {
                        _24108 = _23870 + 0.25;
                    }
                    else
                    {
                        _24108 = _23870;
                    }
                }
                _23941 = _23870;
                break;
            } while(false);
            float _1857 = fast::min(_23868, _23941);
            if (_1857 <= 0.0)
            {
                discard_fragment();
            }
            int _1865 = in.m_660 + 2;
            int2 _8842 = int2(_278.get_width(), _278.get_height());
            int _8843 = _8842.x;
            uint4 _8857 = uint4((_278.read(uint2(int2(spvSMod(_1865, _8843), _1865 / _8843)), 0) * 255.0) + float4(0.5));
            int _1868 = int(((_8857.x | (_8857.y << 8u)) | (_8857.z << 16u)) | (_8857.w << 24u));
            float4 _23953;
            do
            {
                int2 _9059 = int2(_278.get_width(), _278.get_height());
                int _9060 = _9059.x;
                uint4 _9074 = uint4((_278.read(uint2(int2(spvSMod(_1868, _9060), _1868 / _9060)), 0) * 255.0) + float4(0.5));
                int _8889 = int(((_9074.x | (_9074.y << 8u)) | (_9074.z << 16u)) | (_9074.w << 24u));
                if (_8889 == 0)
                {
                    int _8894 = _1868 + 1;
                    int2 _9088 = int2(_278.get_width(), _278.get_height());
                    int _9089 = _9088.x;
                    _23953 = float4(uint4((_278.read(uint2(int2(spvSMod(_8894, _9089), _8894 / _9089)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _8899 = _1868 + 1;
                int2 _9145 = int2(_278.get_width(), _278.get_height());
                int _9146 = _9145.x;
                uint4 _9160 = uint4((_278.read(uint2(int2(spvSMod(_8899, _9146), _8899 / _9146)), 0) * 255.0) + float4(0.5));
                int _9111 = _1868 + 2;
                int2 _9192 = int2(_278.get_width(), _278.get_height());
                int _9193 = _9192.x;
                uint4 _9207 = uint4((_278.read(uint2(int2(spvSMod(_9111, _9193), _9111 / _9193)), 0) * 255.0) + float4(0.5));
                float2 _8901 = in.m_491 - float2(as_type<float>(((_9160.x | (_9160.y << 8u)) | (_9160.z << 16u)) | (_9160.w << 24u)), as_type<float>(((_9207.x | (_9207.y << 8u)) | (_9207.z << 16u)) | (_9207.w << 24u)));
                int _8903 = _1868 + 3;
                int2 _9249 = int2(_278.get_width(), _278.get_height());
                int _9250 = _9249.x;
                uint4 _9264 = uint4((_278.read(uint2(int2(spvSMod(_8903, _9250), _8903 / _9250)), 0) * 255.0) + float4(0.5));
                float _9223 = as_type<float>(((_9264.x | (_9264.y << 8u)) | (_9264.z << 16u)) | (_9264.w << 24u));
                int _9215 = _1868 + 4;
                int2 _9296 = int2(_278.get_width(), _278.get_height());
                int _9297 = _9296.x;
                uint4 _9311 = uint4((_278.read(uint2(int2(spvSMod(_9215, _9297), _9215 / _9297)), 0) * 255.0) + float4(0.5));
                float _23942;
                if (_8889 == 1)
                {
                    _23942 = dot(_8901, float2(_9223, as_type<float>(((_9311.x | (_9311.y << 8u)) | (_9311.z << 16u)) | (_9311.w << 24u))));
                }
                else
                {
                    float _23943;
                    if (_8889 == 2)
                    {
                        _23943 = length(_8901) * _9223;
                    }
                    else
                    {
                        _23943 = fract(((precise::atan2(_8901.y, _8901.x) * 0.15915493667125701904296875) + 0.5) - _9223);
                    }
                    _23942 = _23943;
                }
                int _8935 = _1868 + 5;
                int2 _9337 = int2(_278.get_width(), _278.get_height());
                int _9338 = _9337.x;
                uint4 _9352 = uint4((_278.read(uint2(int2(spvSMod(_8935, _9338), _8935 / _9338)), 0) * 255.0) + float4(0.5));
                int _8937 = int(((_9352.x | (_9352.y << 8u)) | (_9352.z << 16u)) | (_9352.w << 24u));
                float _23944;
                if (_8937 == 1)
                {
                    _23944 = fract(_23942);
                }
                else
                {
                    _23944 = _23942;
                }
                float _23945;
                if (_8937 == 2)
                {
                    _23945 = 1.0 - abs(mod(_23944, 2.0) - 1.0);
                }
                else
                {
                    _23945 = _23944;
                }
                int _8954 = _1868 + 6;
                int2 _9378 = int2(_278.get_width(), _278.get_height());
                int _9379 = _9378.x;
                uint4 _9393 = uint4((_278.read(uint2(int2(spvSMod(_8954, _9379), _8954 / _9379)), 0) * 255.0) + float4(0.5));
                int _8956 = int(((_9393.x | (_9393.y << 8u)) | (_9393.z << 16u)) | (_9393.w << 24u));
                int _8958 = _1868 + 7;
                if (_8956 == 0)
                {
                    _23953 = float4(0.0);
                    break;
                }
                if ((_8956 == 1) || (_23945 <= 0.0))
                {
                    int _8970 = _1868 + 8;
                    int2 _9407 = int2(_278.get_width(), _278.get_height());
                    int _9408 = _9407.x;
                    _23953 = float4(uint4((_278.read(uint2(int2(spvSMod(_8970, _9408), _8970 / _9408)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_23945 >= 1.0)
                {
                    int _8980 = (_8958 + (2 * _8956)) - 1;
                    int2 _9436 = int2(_278.get_width(), _278.get_height());
                    int _9437 = _9436.x;
                    _23953 = float4(uint4((_278.read(uint2(int2(spvSMod(_8980, _9437), _8980 / _9437)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _23948;
                _23948 = _8958;
                int _23946 = 1;
                for (;;)
                {
                    bool _8988 = _23946 < (_8956 - 1);
                    bool _8996;
                    if (_8988)
                    {
                        int _8992 = _23948 + 2;
                        int2 _9483 = int2(_278.get_width(), _278.get_height());
                        int _9484 = _9483.x;
                        uint4 _9498 = uint4((_278.read(uint2(int2(spvSMod(_8992, _9484), _8992 / _9484)), 0) * 255.0) + float4(0.5));
                        _8996 = _23945 > as_type<float>(((_9498.x | (_9498.y << 8u)) | (_9498.z << 16u)) | (_9498.w << 24u));
                    }
                    else
                    {
                        _8996 = _8988;
                    }
                    if (_8996)
                    {
                        _23948 += 2;
                        _23946++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _9530 = int2(_278.get_width(), _278.get_height());
                int _9531 = _9530.x;
                uint4 _9545 = uint4((_278.read(uint2(int2(spvSMod(_23948, _9531), _23948 / _9531)), 0) * 255.0) + float4(0.5));
                float _9504 = as_type<float>(((_9545.x | (_9545.y << 8u)) | (_9545.z << 16u)) | (_9545.w << 24u));
                int _9007 = _23948 + 2;
                int2 _9577 = int2(_278.get_width(), _278.get_height());
                int _9578 = _9577.x;
                uint4 _9592 = uint4((_278.read(uint2(int2(spvSMod(_9007, _9578), _9007 / _9578)), 0) * 255.0) + float4(0.5));
                float _9551 = as_type<float>(((_9592.x | (_9592.y << 8u)) | (_9592.z << 16u)) | (_9592.w << 24u));
                int _9010 = _23948 + 1;
                int2 _9606 = int2(_278.get_width(), _278.get_height());
                int _9607 = _9606.x;
                int _9013 = _23948 + 3;
                int2 _9635 = int2(_278.get_width(), _278.get_height());
                int _9636 = _9635.x;
                float _23951;
                if (_9551 > _9504)
                {
                    _23951 = fast::clamp((_23945 - _9504) / (_9551 - _9504), 0.0, 1.0);
                }
                else
                {
                    _23951 = 0.0;
                }
                _23953 = mix(float4(uint4((_278.read(uint2(int2(spvSMod(_9010, _9607), _9010 / _9607)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_278.read(uint2(int2(spvSMod(_9013, _9636), _9013 / _9636)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_23951));
                break;
            } while(false);
            int _1876 = in.m_660 + 3;
            int2 _9682 = int2(_278.get_width(), _278.get_height());
            int _9683 = _9682.x;
            uint4 _9697 = uint4((_278.read(uint2(int2(spvSMod(_1876, _9683), _1876 / _9683)), 0) * 255.0) + float4(0.5));
            out.m_1656 = float4(_23953.xyz, (_23953.w * as_type<float>(((_9697.x | (_9697.y << 8u)) | (_9697.z << 16u)) | (_9697.w << 24u))) * _1857);
            break;
        }
        bool _1888 = _1567 == 4;
        bool _1890 = _1567 == 5;
        bool _1893 = _1567 == 6;
        bool _1894 = (_1888 || _1890) || _1893;
        if (_1894)
        {
            int _1899 = in.m_660 + 4;
            int2 _9760 = int2(_278.get_width(), _278.get_height());
            int _9761 = _9760.x;
            uint4 _9775 = uint4((_278.read(uint2(int2(spvSMod(_1899, _9761), _1899 / _9761)), 0) * 255.0) + float4(0.5));
            int _9726 = in.m_660 + 5;
            int2 _9807 = int2(_278.get_width(), _278.get_height());
            int _9808 = _9807.x;
            uint4 _9822 = uint4((_278.read(uint2(int2(spvSMod(_9726, _9808), _9726 / _9808)), 0) * 255.0) + float4(0.5));
            int _9709 = in.m_660 + 6;
            int2 _9864 = int2(_278.get_width(), _278.get_height());
            int _9865 = _9864.x;
            uint4 _9879 = uint4((_278.read(uint2(int2(spvSMod(_9709, _9865), _9709 / _9865)), 0) * 255.0) + float4(0.5));
            int _9830 = in.m_660 + 7;
            int2 _9911 = int2(_278.get_width(), _278.get_height());
            int _9912 = _9911.x;
            uint4 _9926 = uint4((_278.read(uint2(int2(spvSMod(_9830, _9912), _9830 / _9912)), 0) * 255.0) + float4(0.5));
            int _9716 = in.m_660 + 8;
            int2 _9968 = int2(_278.get_width(), _278.get_height());
            int _9969 = _9968.x;
            uint4 _9983 = uint4((_278.read(uint2(int2(spvSMod(_9716, _9969), _9716 / _9969)), 0) * 255.0) + float4(0.5));
            int _9934 = in.m_660 + 9;
            int2 _10015 = int2(_278.get_width(), _278.get_height());
            int _10016 = _10015.x;
            uint4 _10030 = uint4((_278.read(uint2(int2(spvSMod(_9934, _10016), _9934 / _10016)), 0) * 255.0) + float4(0.5));
            float2 _9718 = ((float2(as_type<float>(((_9775.x | (_9775.y << 8u)) | (_9775.z << 16u)) | (_9775.w << 24u)), as_type<float>(((_9822.x | (_9822.y << 8u)) | (_9822.z << 16u)) | (_9822.w << 24u))) * in.m_491.x) + (float2(as_type<float>(((_9879.x | (_9879.y << 8u)) | (_9879.z << 16u)) | (_9879.w << 24u)), as_type<float>(((_9926.x | (_9926.y << 8u)) | (_9926.z << 16u)) | (_9926.w << 24u))) * in.m_491.y)) + float2(as_type<float>(((_9983.x | (_9983.y << 8u)) | (_9983.z << 16u)) | (_9983.w << 24u)), as_type<float>(((_10030.x | (_10030.y << 8u)) | (_10030.z << 16u)) | (_10030.w << 24u)));
            int2 _10086 = int2(_278.get_width(), _278.get_height());
            int _10087 = _10086.x;
            uint4 _10101 = uint4((_278.read(uint2(int2(spvSMod(_1662, _10087), _1662 / _10087)), 0) * 255.0) + float4(0.5));
            int _10052 = in.m_660 + 11;
            int2 _10133 = int2(_278.get_width(), _278.get_height());
            int _10134 = _10133.x;
            uint4 _10148 = uint4((_278.read(uint2(int2(spvSMod(_10052, _10134), _10052 / _10134)), 0) * 255.0) + float4(0.5));
            int _10038 = in.m_660 + 12;
            int2 _10190 = int2(_278.get_width(), _278.get_height());
            int _10191 = _10190.x;
            uint4 _10205 = uint4((_278.read(uint2(int2(spvSMod(_10038, _10191), _10038 / _10191)), 0) * 255.0) + float4(0.5));
            int _10156 = in.m_660 + 13;
            int2 _10237 = int2(_278.get_width(), _278.get_height());
            int _10238 = _10237.x;
            uint4 _10252 = uint4((_278.read(uint2(int2(spvSMod(_10156, _10238), _10156 / _10238)), 0) * 255.0) + float4(0.5));
            float4 _10044 = float4(as_type<float>(((_10101.x | (_10101.y << 8u)) | (_10101.z << 16u)) | (_10101.w << 24u)), as_type<float>(((_10148.x | (_10148.y << 8u)) | (_10148.z << 16u)) | (_10148.w << 24u)), as_type<float>(((_10205.x | (_10205.y << 8u)) | (_10205.z << 16u)) | (_10205.w << 24u)), as_type<float>(((_10252.x | (_10252.y << 8u)) | (_10252.z << 16u)) | (_10252.w << 24u)));
            float2 _1910 = fwidth(_9718);
            float2 _1911 = fast::max(_1910, float2(9.9999997473787516355514526367188e-05));
            float2 _1916 = _9718 - _10044.xy;
            float2 _1921 = fast::min(_1916, _10044.zw - _9718);
            float _1937 = fast::clamp((_1921.x / _1911.x) + 0.5, 0.0, 1.0) * fast::clamp((_1921.y / _1911.y) + 0.5, 0.0, 1.0);
            if (_1937 <= 0.0)
            {
                discard_fragment();
            }
            float _23729;
            do
            {
                int _10264 = in.m_660 + 1;
                int2 _10325 = int2(_278.get_width(), _278.get_height());
                int _10326 = _10325.x;
                uint4 _10340 = uint4((_278.read(uint2(int2(spvSMod(_10264, _10326), _10264 / _10326)), 0) * 255.0) + float4(0.5));
                if (int(((_10340.x | (_10340.y << 8u)) | (_10340.z << 16u)) | (_10340.w << 24u)) == 0)
                {
                    _23729 = 1.0;
                    break;
                }
                float _23662;
                _23662 = 0.0;
                bool _23689;
                float _24095;
                bool _23692;
                for (int _23661 = 0; _23661 < 4; _23692 = _23689, _23662 = _24095, _23661++)
                {
                    float2 _10287 = in.m_491 + ((float2(float(_23661 & 1), float(_23661 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _10516 = int2(_278.get_width(), _278.get_height());
                        int _10517 = _10516.x;
                        uint4 _10531 = uint4((_278.read(uint2(int2(spvSMod(_10264, _10517), _10264 / _10517)), 0) * 255.0) + float4(0.5));
                        int _10369 = int(((_10531.x | (_10531.y << 8u)) | (_10531.z << 16u)) | (_10531.w << 24u));
                        bool _23679;
                        bool _23690;
                        int _23663 = _10369;
                        for (;;)
                        {
                            if (_23663 != 0)
                            {
                                int _10376 = _23663 + 2;
                                int2 _10594 = int2(_278.get_width(), _278.get_height());
                                int _10595 = _10594.x;
                                uint4 _10609 = uint4((_278.read(uint2(int2(spvSMod(_10376, _10595), _10376 / _10595)), 0) * 255.0) + float4(0.5));
                                int _10560 = _23663 + 3;
                                int2 _10641 = int2(_278.get_width(), _278.get_height());
                                int _10642 = _10641.x;
                                uint4 _10656 = uint4((_278.read(uint2(int2(spvSMod(_10560, _10642), _10560 / _10642)), 0) * 255.0) + float4(0.5));
                                int _10543 = _23663 + 4;
                                int2 _10698 = int2(_278.get_width(), _278.get_height());
                                int _10699 = _10698.x;
                                uint4 _10713 = uint4((_278.read(uint2(int2(spvSMod(_10543, _10699), _10543 / _10699)), 0) * 255.0) + float4(0.5));
                                int _10664 = _23663 + 5;
                                int2 _10745 = int2(_278.get_width(), _278.get_height());
                                int _10746 = _10745.x;
                                uint4 _10760 = uint4((_278.read(uint2(int2(spvSMod(_10664, _10746), _10664 / _10746)), 0) * 255.0) + float4(0.5));
                                int _10550 = _23663 + 6;
                                int2 _10802 = int2(_278.get_width(), _278.get_height());
                                int _10803 = _10802.x;
                                uint4 _10817 = uint4((_278.read(uint2(int2(spvSMod(_10550, _10803), _10550 / _10803)), 0) * 255.0) + float4(0.5));
                                int _10768 = _23663 + 7;
                                int2 _10849 = int2(_278.get_width(), _278.get_height());
                                int _10850 = _10849.x;
                                uint4 _10864 = uint4((_278.read(uint2(int2(spvSMod(_10768, _10850), _10768 / _10850)), 0) * 255.0) + float4(0.5));
                                float2 _10552 = ((float2(as_type<float>(((_10609.x | (_10609.y << 8u)) | (_10609.z << 16u)) | (_10609.w << 24u)), as_type<float>(((_10656.x | (_10656.y << 8u)) | (_10656.z << 16u)) | (_10656.w << 24u))) * _10287.x) + (float2(as_type<float>(((_10713.x | (_10713.y << 8u)) | (_10713.z << 16u)) | (_10713.w << 24u)), as_type<float>(((_10760.x | (_10760.y << 8u)) | (_10760.z << 16u)) | (_10760.w << 24u))) * _10287.y)) + float2(as_type<float>(((_10817.x | (_10817.y << 8u)) | (_10817.z << 16u)) | (_10817.w << 24u)), as_type<float>(((_10864.x | (_10864.y << 8u)) | (_10864.z << 16u)) | (_10864.w << 24u)));
                                int _10380 = _23663 + 1;
                                int2 _10890 = int2(_278.get_width(), _278.get_height());
                                int _10891 = _10890.x;
                                uint4 _10905 = uint4((_278.read(uint2(int2(spvSMod(_10380, _10891), _10380 / _10891)), 0) * 255.0) + float4(0.5));
                                if (int(((_10905.x | (_10905.y << 8u)) | (_10905.z << 16u)) | (_10905.w << 24u)) == 1)
                                {
                                    int _10386 = _23663 + 9;
                                    int2 _10931 = int2(_278.get_width(), _278.get_height());
                                    int _10932 = _10931.x;
                                    uint4 _10946 = uint4((_278.read(uint2(int2(spvSMod(_10386, _10932), _10386 / _10932)), 0) * 255.0) + float4(0.5));
                                    int _10388 = int(((_10946.x | (_10946.y << 8u)) | (_10946.z << 16u)) | (_10946.w << 24u));
                                    int _10390 = _23663 + 10;
                                    int _23670;
                                    _23670 = 0;
                                    int _24098;
                                    for (int _23668 = _10390; _23668 < (_10390 + (_10388 * 4)); _23670 = _24098, _23668 += 4)
                                    {
                                        int2 _11002 = int2(_278.get_width(), _278.get_height());
                                        int _11003 = _11002.x;
                                        uint4 _11017 = uint4((_278.read(uint2(int2(spvSMod(_23668, _11003), _23668 / _11003)), 0) * 255.0) + float4(0.5));
                                        float _10976 = as_type<float>(((_11017.x | (_11017.y << 8u)) | (_11017.z << 16u)) | (_11017.w << 24u));
                                        int _10968 = _23668 + 1;
                                        int2 _11049 = int2(_278.get_width(), _278.get_height());
                                        int _11050 = _11049.x;
                                        uint4 _11064 = uint4((_278.read(uint2(int2(spvSMod(_10968, _11050), _10968 / _11050)), 0) * 255.0) + float4(0.5));
                                        float _11023 = as_type<float>(((_11064.x | (_11064.y << 8u)) | (_11064.z << 16u)) | (_11064.w << 24u));
                                        int _10954 = _23668 + 2;
                                        int2 _11106 = int2(_278.get_width(), _278.get_height());
                                        int _11107 = _11106.x;
                                        uint4 _11121 = uint4((_278.read(uint2(int2(spvSMod(_10954, _11107), _10954 / _11107)), 0) * 255.0) + float4(0.5));
                                        int _11072 = _23668 + 3;
                                        int2 _11153 = int2(_278.get_width(), _278.get_height());
                                        int _11154 = _11153.x;
                                        uint4 _11168 = uint4((_278.read(uint2(int2(spvSMod(_11072, _11154), _11072 / _11154)), 0) * 255.0) + float4(0.5));
                                        float _11127 = as_type<float>(((_11168.x | (_11168.y << 8u)) | (_11168.z << 16u)) | (_11168.w << 24u));
                                        bool _10413 = (_11023 <= _10552.y) != (_11127 <= _10552.y);
                                        bool _10439;
                                        if (_10413)
                                        {
                                            _10439 = (_10976 + (((_10552.y - _11023) * (as_type<float>(((_11121.x | (_11121.y << 8u)) | (_11121.z << 16u)) | (_11121.w << 24u)) - _10976)) / (_11127 - _11023))) > _10552.x;
                                        }
                                        else
                                        {
                                            _10439 = _10413;
                                        }
                                        if (_10439)
                                        {
                                            _24098 = _23670 + ((_11127 > _11023) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _24098 = _23670;
                                        }
                                    }
                                    int _10455 = _23663 + 8;
                                    int2 _11194 = int2(_278.get_width(), _278.get_height());
                                    int _11195 = _11194.x;
                                    uint4 _11209 = uint4((_278.read(uint2(int2(spvSMod(_10455, _11195), _10455 / _11195)), 0) * 255.0) + float4(0.5));
                                    bool _23671;
                                    if ((((_11209.x | (_11209.y << 8u)) | (_11209.z << 16u)) | (_11209.w << 24u)) == 0u)
                                    {
                                        _23671 = _23670 == 0;
                                    }
                                    else
                                    {
                                        _23671 = (_23670 & 1) == 0;
                                    }
                                    if (_23671)
                                    {
                                        _23690 = false;
                                        _23679 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _10471 = _23663 + 8;
                                    int2 _11265 = int2(_278.get_width(), _278.get_height());
                                    int _11266 = _11265.x;
                                    uint4 _11280 = uint4((_278.read(uint2(int2(spvSMod(_10471, _11266), _10471 / _11266)), 0) * 255.0) + float4(0.5));
                                    int _11231 = _23663 + 9;
                                    int2 _11312 = int2(_278.get_width(), _278.get_height());
                                    int _11313 = _11312.x;
                                    uint4 _11327 = uint4((_278.read(uint2(int2(spvSMod(_11231, _11313), _11231 / _11313)), 0) * 255.0) + float4(0.5));
                                    int _11217 = _23663 + 10;
                                    int2 _11369 = int2(_278.get_width(), _278.get_height());
                                    int _11370 = _11369.x;
                                    uint4 _11384 = uint4((_278.read(uint2(int2(spvSMod(_11217, _11370), _11217 / _11370)), 0) * 255.0) + float4(0.5));
                                    int _11335 = _23663 + 11;
                                    int2 _11416 = int2(_278.get_width(), _278.get_height());
                                    int _11417 = _11416.x;
                                    uint4 _11431 = uint4((_278.read(uint2(int2(spvSMod(_11335, _11417), _11335 / _11417)), 0) * 255.0) + float4(0.5));
                                    float4 _11223 = float4(as_type<float>(((_11280.x | (_11280.y << 8u)) | (_11280.z << 16u)) | (_11280.w << 24u)), as_type<float>(((_11327.x | (_11327.y << 8u)) | (_11327.z << 16u)) | (_11327.w << 24u)), as_type<float>(((_11384.x | (_11384.y << 8u)) | (_11384.z << 16u)) | (_11384.w << 24u)), as_type<float>(((_11431.x | (_11431.y << 8u)) | (_11431.z << 16u)) | (_11431.w << 24u)));
                                    int _10474 = _23663 + 12;
                                    int2 _11487 = int2(_278.get_width(), _278.get_height());
                                    int _11488 = _11487.x;
                                    uint4 _11502 = uint4((_278.read(uint2(int2(spvSMod(_10474, _11488), _10474 / _11488)), 0) * 255.0) + float4(0.5));
                                    int _11453 = _23663 + 13;
                                    int2 _11534 = int2(_278.get_width(), _278.get_height());
                                    int _11535 = _11534.x;
                                    uint4 _11549 = uint4((_278.read(uint2(int2(spvSMod(_11453, _11535), _11453 / _11535)), 0) * 255.0) + float4(0.5));
                                    int _11439 = _23663 + 14;
                                    int2 _11591 = int2(_278.get_width(), _278.get_height());
                                    int _11592 = _11591.x;
                                    uint4 _11606 = uint4((_278.read(uint2(int2(spvSMod(_11439, _11592), _11439 / _11592)), 0) * 255.0) + float4(0.5));
                                    int _11557 = _23663 + 15;
                                    int2 _11638 = int2(_278.get_width(), _278.get_height());
                                    int _11639 = _11638.x;
                                    uint4 _11653 = uint4((_278.read(uint2(int2(spvSMod(_11557, _11639), _11557 / _11639)), 0) * 255.0) + float4(0.5));
                                    bool _23667;
                                    do
                                    {
                                        bool _11670 = any(_10552 < _11223.xy);
                                        bool _11679;
                                        if (!_11670)
                                        {
                                            _11679 = any(_10552 >= _11223.zw);
                                        }
                                        else
                                        {
                                            _11679 = _11670;
                                        }
                                        if (_11679)
                                        {
                                            _23667 = false;
                                            break;
                                        }
                                        float2 _11687 = (_11223.zw - _11223.xy) * 0.5;
                                        float2 _11693 = _10552 - (_11223.xy + _11687);
                                        float _23666;
                                        if (_11693.y < 0.0)
                                        {
                                            _23666 = (_11693.x < 0.0) ? as_type<float>(((_11502.x | (_11502.y << 8u)) | (_11502.z << 16u)) | (_11502.w << 24u)) : as_type<float>(((_11549.x | (_11549.y << 8u)) | (_11549.z << 16u)) | (_11549.w << 24u));
                                        }
                                        else
                                        {
                                            _23666 = (_11693.x < 0.0) ? as_type<float>(((_11653.x | (_11653.y << 8u)) | (_11653.z << 16u)) | (_11653.w << 24u)) : as_type<float>(((_11606.x | (_11606.y << 8u)) | (_11606.z << 16u)) | (_11606.w << 24u));
                                        }
                                        float2 _11731 = fast::max((abs(_11693) - _11687) + float2(_23666), float2(0.0));
                                        _23667 = dot(_11731, _11731) <= (_23666 * _23666);
                                        break;
                                    } while(false);
                                    if (!_23667)
                                    {
                                        _23690 = false;
                                        _23679 = true;
                                        break;
                                    }
                                }
                                int2 _11766 = int2(_278.get_width(), _278.get_height());
                                int _11767 = _11766.x;
                                uint4 _11781 = uint4((_278.read(uint2(int2(spvSMod(_23663, _11767), _23663 / _11767)), 0) * 255.0) + float4(0.5));
                                _23663 = int(((_11781.x | (_11781.y << 8u)) | (_11781.z << 16u)) | (_11781.w << 24u));
                                continue;
                            }
                            else
                            {
                                _23690 = _23692;
                                _23679 = false;
                                break;
                            }
                        }
                        if (_23679)
                        {
                            _23689 = _23690;
                            break;
                        }
                        _23689 = true;
                        break;
                    } while(false);
                    if (_23689)
                    {
                        _24095 = _23662 + 0.25;
                    }
                    else
                    {
                        _24095 = _23662;
                    }
                }
                _23729 = _23662;
                break;
            } while(false);
            float _1947 = fast::min(_1937, _23729);
            if (_1947 <= 0.0)
            {
                discard_fragment();
            }
            int _1955 = in.m_660 + 2;
            int2 _11807 = int2(_278.get_width(), _278.get_height());
            int _11808 = _11807.x;
            uint4 _11822 = uint4((_278.read(uint2(int2(spvSMod(_1955, _11808), _1955 / _11808)), 0) * 255.0) + float4(0.5));
            int _1958 = int(((_11822.x | (_11822.y << 8u)) | (_11822.z << 16u)) | (_11822.w << 24u));
            float4 _23741;
            do
            {
                int2 _12024 = int2(_278.get_width(), _278.get_height());
                int _12025 = _12024.x;
                uint4 _12039 = uint4((_278.read(uint2(int2(spvSMod(_1958, _12025), _1958 / _12025)), 0) * 255.0) + float4(0.5));
                int _11854 = int(((_12039.x | (_12039.y << 8u)) | (_12039.z << 16u)) | (_12039.w << 24u));
                if (_11854 == 0)
                {
                    int _11859 = _1958 + 1;
                    int2 _12053 = int2(_278.get_width(), _278.get_height());
                    int _12054 = _12053.x;
                    _23741 = float4(uint4((_278.read(uint2(int2(spvSMod(_11859, _12054), _11859 / _12054)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _11864 = _1958 + 1;
                int2 _12110 = int2(_278.get_width(), _278.get_height());
                int _12111 = _12110.x;
                uint4 _12125 = uint4((_278.read(uint2(int2(spvSMod(_11864, _12111), _11864 / _12111)), 0) * 255.0) + float4(0.5));
                int _12076 = _1958 + 2;
                int2 _12157 = int2(_278.get_width(), _278.get_height());
                int _12158 = _12157.x;
                uint4 _12172 = uint4((_278.read(uint2(int2(spvSMod(_12076, _12158), _12076 / _12158)), 0) * 255.0) + float4(0.5));
                float2 _11866 = in.m_491 - float2(as_type<float>(((_12125.x | (_12125.y << 8u)) | (_12125.z << 16u)) | (_12125.w << 24u)), as_type<float>(((_12172.x | (_12172.y << 8u)) | (_12172.z << 16u)) | (_12172.w << 24u)));
                int _11868 = _1958 + 3;
                int2 _12214 = int2(_278.get_width(), _278.get_height());
                int _12215 = _12214.x;
                uint4 _12229 = uint4((_278.read(uint2(int2(spvSMod(_11868, _12215), _11868 / _12215)), 0) * 255.0) + float4(0.5));
                float _12188 = as_type<float>(((_12229.x | (_12229.y << 8u)) | (_12229.z << 16u)) | (_12229.w << 24u));
                int _12180 = _1958 + 4;
                int2 _12261 = int2(_278.get_width(), _278.get_height());
                int _12262 = _12261.x;
                uint4 _12276 = uint4((_278.read(uint2(int2(spvSMod(_12180, _12262), _12180 / _12262)), 0) * 255.0) + float4(0.5));
                float _23730;
                if (_11854 == 1)
                {
                    _23730 = dot(_11866, float2(_12188, as_type<float>(((_12276.x | (_12276.y << 8u)) | (_12276.z << 16u)) | (_12276.w << 24u))));
                }
                else
                {
                    float _23731;
                    if (_11854 == 2)
                    {
                        _23731 = length(_11866) * _12188;
                    }
                    else
                    {
                        _23731 = fract(((precise::atan2(_11866.y, _11866.x) * 0.15915493667125701904296875) + 0.5) - _12188);
                    }
                    _23730 = _23731;
                }
                int _11900 = _1958 + 5;
                int2 _12302 = int2(_278.get_width(), _278.get_height());
                int _12303 = _12302.x;
                uint4 _12317 = uint4((_278.read(uint2(int2(spvSMod(_11900, _12303), _11900 / _12303)), 0) * 255.0) + float4(0.5));
                int _11902 = int(((_12317.x | (_12317.y << 8u)) | (_12317.z << 16u)) | (_12317.w << 24u));
                float _23732;
                if (_11902 == 1)
                {
                    _23732 = fract(_23730);
                }
                else
                {
                    _23732 = _23730;
                }
                float _23733;
                if (_11902 == 2)
                {
                    _23733 = 1.0 - abs(mod(_23732, 2.0) - 1.0);
                }
                else
                {
                    _23733 = _23732;
                }
                int _11919 = _1958 + 6;
                int2 _12343 = int2(_278.get_width(), _278.get_height());
                int _12344 = _12343.x;
                uint4 _12358 = uint4((_278.read(uint2(int2(spvSMod(_11919, _12344), _11919 / _12344)), 0) * 255.0) + float4(0.5));
                int _11921 = int(((_12358.x | (_12358.y << 8u)) | (_12358.z << 16u)) | (_12358.w << 24u));
                int _11923 = _1958 + 7;
                if (_11921 == 0)
                {
                    _23741 = float4(0.0);
                    break;
                }
                if ((_11921 == 1) || (_23733 <= 0.0))
                {
                    int _11935 = _1958 + 8;
                    int2 _12372 = int2(_278.get_width(), _278.get_height());
                    int _12373 = _12372.x;
                    _23741 = float4(uint4((_278.read(uint2(int2(spvSMod(_11935, _12373), _11935 / _12373)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_23733 >= 1.0)
                {
                    int _11945 = (_11923 + (2 * _11921)) - 1;
                    int2 _12401 = int2(_278.get_width(), _278.get_height());
                    int _12402 = _12401.x;
                    _23741 = float4(uint4((_278.read(uint2(int2(spvSMod(_11945, _12402), _11945 / _12402)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _23736;
                _23736 = _11923;
                int _23734 = 1;
                for (;;)
                {
                    bool _11953 = _23734 < (_11921 - 1);
                    bool _11961;
                    if (_11953)
                    {
                        int _11957 = _23736 + 2;
                        int2 _12448 = int2(_278.get_width(), _278.get_height());
                        int _12449 = _12448.x;
                        uint4 _12463 = uint4((_278.read(uint2(int2(spvSMod(_11957, _12449), _11957 / _12449)), 0) * 255.0) + float4(0.5));
                        _11961 = _23733 > as_type<float>(((_12463.x | (_12463.y << 8u)) | (_12463.z << 16u)) | (_12463.w << 24u));
                    }
                    else
                    {
                        _11961 = _11953;
                    }
                    if (_11961)
                    {
                        _23736 += 2;
                        _23734++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _12495 = int2(_278.get_width(), _278.get_height());
                int _12496 = _12495.x;
                uint4 _12510 = uint4((_278.read(uint2(int2(spvSMod(_23736, _12496), _23736 / _12496)), 0) * 255.0) + float4(0.5));
                float _12469 = as_type<float>(((_12510.x | (_12510.y << 8u)) | (_12510.z << 16u)) | (_12510.w << 24u));
                int _11972 = _23736 + 2;
                int2 _12542 = int2(_278.get_width(), _278.get_height());
                int _12543 = _12542.x;
                uint4 _12557 = uint4((_278.read(uint2(int2(spvSMod(_11972, _12543), _11972 / _12543)), 0) * 255.0) + float4(0.5));
                float _12516 = as_type<float>(((_12557.x | (_12557.y << 8u)) | (_12557.z << 16u)) | (_12557.w << 24u));
                int _11975 = _23736 + 1;
                int2 _12571 = int2(_278.get_width(), _278.get_height());
                int _12572 = _12571.x;
                int _11978 = _23736 + 3;
                int2 _12600 = int2(_278.get_width(), _278.get_height());
                int _12601 = _12600.x;
                float _23739;
                if (_12516 > _12469)
                {
                    _23739 = fast::clamp((_23733 - _12469) / (_12516 - _12469), 0.0, 1.0);
                }
                else
                {
                    _23739 = 0.0;
                }
                _23741 = mix(float4(uint4((_278.read(uint2(int2(spvSMod(_11975, _12572), _11975 / _12572)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_278.read(uint2(int2(spvSMod(_11978, _12601), _11978 / _12601)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_23739));
                break;
            } while(false);
            int _1963 = in.m_660 + 14;
            int2 _12671 = int2(_278.get_width(), _278.get_height());
            int _12672 = _12671.x;
            uint4 _12686 = uint4((_278.read(uint2(int2(spvSMod(_1963, _12672), _1963 / _12672)), 0) * 255.0) + float4(0.5));
            int _12637 = in.m_660 + 15;
            int2 _12718 = int2(_278.get_width(), _278.get_height());
            int _12719 = _12718.x;
            uint4 _12733 = uint4((_278.read(uint2(int2(spvSMod(_12637, _12719), _12637 / _12719)), 0) * 255.0) + float4(0.5));
            int _12623 = in.m_660 + 16;
            int2 _12775 = int2(_278.get_width(), _278.get_height());
            int _12776 = _12775.x;
            uint4 _12790 = uint4((_278.read(uint2(int2(spvSMod(_12623, _12776), _12623 / _12776)), 0) * 255.0) + float4(0.5));
            int _12741 = in.m_660 + 17;
            int2 _12822 = int2(_278.get_width(), _278.get_height());
            int _12823 = _12822.x;
            uint4 _12837 = uint4((_278.read(uint2(int2(spvSMod(_12741, _12823), _12741 / _12823)), 0) * 255.0) + float4(0.5));
            float4 _12629 = float4(as_type<float>(((_12686.x | (_12686.y << 8u)) | (_12686.z << 16u)) | (_12686.w << 24u)), as_type<float>(((_12733.x | (_12733.y << 8u)) | (_12733.z << 16u)) | (_12733.w << 24u)), as_type<float>(((_12790.x | (_12790.y << 8u)) | (_12790.z << 16u)) | (_12790.w << 24u)), as_type<float>(((_12837.x | (_12837.y << 8u)) | (_12837.z << 16u)) | (_12837.w << 24u)));
            float2 _1975 = _10044.zw - _10044.xy;
            float4 _23804;
            if (_1893)
            {
                float4 _23803;
                do
                {
                    float2 _12884 = fast::max(_1975, float2(9.9999997473787516355514526367188e-05));
                    int _12892 = in.m_660 + 39;
                    int2 _13125 = int2(_278.get_width(), _278.get_height());
                    int _13126 = _13125.x;
                    uint4 _13140 = uint4((_278.read(uint2(int2(spvSMod(_12892, _13126), _12892 / _13126)), 0) * 255.0) + float4(0.5));
                    int _13091 = in.m_660 + 40;
                    int2 _13172 = int2(_278.get_width(), _278.get_height());
                    int _13173 = _13172.x;
                    uint4 _13187 = uint4((_278.read(uint2(int2(spvSMod(_13091, _13173), _13091 / _13173)), 0) * 255.0) + float4(0.5));
                    float2 _12899 = (_1916 / _12884) - (float2(as_type<float>(((_13140.x | (_13140.y << 8u)) | (_13140.z << 16u)) | (_13140.w << 24u)), as_type<float>(((_13187.x | (_13187.y << 8u)) | (_13187.z << 16u)) | (_13187.w << 24u))) / fast::max(_12884, float2(1.0)));
                    bool _12902 = any(_12899 < float2(0.0));
                    bool _12909;
                    if (!_12902)
                    {
                        _12909 = any(_12899 > float2(1.0));
                    }
                    else
                    {
                        _12909 = _12902;
                    }
                    if (_12909)
                    {
                        _23803 = float4(0.0);
                        break;
                    }
                    float4 _12919 = _1159.sample(_1159Smplr, mix(_12629.xy, _12629.zw, _12899));
                    int _12921 = in.m_660 + 18;
                    int2 _13213 = int2(_278.get_width(), _278.get_height());
                    int _13214 = _13213.x;
                    uint4 _13228 = uint4((_278.read(uint2(int2(spvSMod(_12921, _13214), _12921 / _13214)), 0) * 255.0) + float4(0.5));
                    if (int(((_13228.x | (_13228.y << 8u)) | (_13228.z << 16u)) | (_13228.w << 24u)) == 0)
                    {
                        _23803 = _12919;
                        break;
                    }
                    float _12929 = _12919.w;
                    float3 _23802;
                    if (_12929 > 9.9999997473787516355514526367188e-05)
                    {
                        _23802 = _12919.xyz / float3(_12929);
                    }
                    else
                    {
                        _23802 = float3(0.0);
                    }
                    int _12942 = in.m_660 + 19;
                    int2 _13260 = int2(_278.get_width(), _278.get_height());
                    int _13261 = _13260.x;
                    uint4 _13275 = uint4((_278.read(uint2(int2(spvSMod(_12942, _13261), _12942 / _13261)), 0) * 255.0) + float4(0.5));
                    int _12950 = in.m_660 + 20;
                    int2 _13307 = int2(_278.get_width(), _278.get_height());
                    int _13308 = _13307.x;
                    uint4 _13322 = uint4((_278.read(uint2(int2(spvSMod(_12950, _13308), _12950 / _13308)), 0) * 255.0) + float4(0.5));
                    int _12957 = in.m_660 + 21;
                    int2 _13354 = int2(_278.get_width(), _278.get_height());
                    int _13355 = _13354.x;
                    uint4 _13369 = uint4((_278.read(uint2(int2(spvSMod(_12957, _13355), _12957 / _13355)), 0) * 255.0) + float4(0.5));
                    int _12964 = in.m_660 + 22;
                    int2 _13401 = int2(_278.get_width(), _278.get_height());
                    int _13402 = _13401.x;
                    uint4 _13416 = uint4((_278.read(uint2(int2(spvSMod(_12964, _13402), _12964 / _13402)), 0) * 255.0) + float4(0.5));
                    int _12970 = in.m_660 + 23;
                    int2 _13448 = int2(_278.get_width(), _278.get_height());
                    int _13449 = _13448.x;
                    uint4 _13463 = uint4((_278.read(uint2(int2(spvSMod(_12970, _13449), _12970 / _13449)), 0) * 255.0) + float4(0.5));
                    int _12974 = in.m_660 + 24;
                    int2 _13495 = int2(_278.get_width(), _278.get_height());
                    int _13496 = _13495.x;
                    uint4 _13510 = uint4((_278.read(uint2(int2(spvSMod(_12974, _13496), _12974 / _13496)), 0) * 255.0) + float4(0.5));
                    int _12980 = in.m_660 + 25;
                    int2 _13542 = int2(_278.get_width(), _278.get_height());
                    int _13543 = _13542.x;
                    uint4 _13557 = uint4((_278.read(uint2(int2(spvSMod(_12980, _13543), _12980 / _13543)), 0) * 255.0) + float4(0.5));
                    int _12987 = in.m_660 + 26;
                    int2 _13589 = int2(_278.get_width(), _278.get_height());
                    int _13590 = _13589.x;
                    uint4 _13604 = uint4((_278.read(uint2(int2(spvSMod(_12987, _13590), _12987 / _13590)), 0) * 255.0) + float4(0.5));
                    int _12994 = in.m_660 + 27;
                    int2 _13636 = int2(_278.get_width(), _278.get_height());
                    int _13637 = _13636.x;
                    uint4 _13651 = uint4((_278.read(uint2(int2(spvSMod(_12994, _13637), _12994 / _13637)), 0) * 255.0) + float4(0.5));
                    int _13000 = in.m_660 + 28;
                    int2 _13683 = int2(_278.get_width(), _278.get_height());
                    int _13684 = _13683.x;
                    uint4 _13698 = uint4((_278.read(uint2(int2(spvSMod(_13000, _13684), _13000 / _13684)), 0) * 255.0) + float4(0.5));
                    int _13004 = in.m_660 + 29;
                    int2 _13730 = int2(_278.get_width(), _278.get_height());
                    int _13731 = _13730.x;
                    uint4 _13745 = uint4((_278.read(uint2(int2(spvSMod(_13004, _13731), _13004 / _13731)), 0) * 255.0) + float4(0.5));
                    int _13010 = in.m_660 + 30;
                    int2 _13777 = int2(_278.get_width(), _278.get_height());
                    int _13778 = _13777.x;
                    uint4 _13792 = uint4((_278.read(uint2(int2(spvSMod(_13010, _13778), _13010 / _13778)), 0) * 255.0) + float4(0.5));
                    int _13017 = in.m_660 + 31;
                    int2 _13824 = int2(_278.get_width(), _278.get_height());
                    int _13825 = _13824.x;
                    uint4 _13839 = uint4((_278.read(uint2(int2(spvSMod(_13017, _13825), _13017 / _13825)), 0) * 255.0) + float4(0.5));
                    int _13024 = in.m_660 + 32;
                    int2 _13871 = int2(_278.get_width(), _278.get_height());
                    int _13872 = _13871.x;
                    uint4 _13886 = uint4((_278.read(uint2(int2(spvSMod(_13024, _13872), _13024 / _13872)), 0) * 255.0) + float4(0.5));
                    int _13030 = in.m_660 + 33;
                    int2 _13918 = int2(_278.get_width(), _278.get_height());
                    int _13919 = _13918.x;
                    uint4 _13933 = uint4((_278.read(uint2(int2(spvSMod(_13030, _13919), _13030 / _13919)), 0) * 255.0) + float4(0.5));
                    int _13034 = in.m_660 + 34;
                    int2 _13965 = int2(_278.get_width(), _278.get_height());
                    int _13966 = _13965.x;
                    uint4 _13980 = uint4((_278.read(uint2(int2(spvSMod(_13034, _13966), _13034 / _13966)), 0) * 255.0) + float4(0.5));
                    int _13040 = in.m_660 + 35;
                    int2 _14012 = int2(_278.get_width(), _278.get_height());
                    int _14013 = _14012.x;
                    uint4 _14027 = uint4((_278.read(uint2(int2(spvSMod(_13040, _14013), _13040 / _14013)), 0) * 255.0) + float4(0.5));
                    int _13047 = in.m_660 + 36;
                    int2 _14059 = int2(_278.get_width(), _278.get_height());
                    int _14060 = _14059.x;
                    uint4 _14074 = uint4((_278.read(uint2(int2(spvSMod(_13047, _14060), _13047 / _14060)), 0) * 255.0) + float4(0.5));
                    int _13054 = in.m_660 + 37;
                    int2 _14106 = int2(_278.get_width(), _278.get_height());
                    int _14107 = _14106.x;
                    uint4 _14121 = uint4((_278.read(uint2(int2(spvSMod(_13054, _14107), _13054 / _14107)), 0) * 255.0) + float4(0.5));
                    int _13060 = in.m_660 + 38;
                    int2 _14153 = int2(_278.get_width(), _278.get_height());
                    int _14154 = _14153.x;
                    uint4 _14168 = uint4((_278.read(uint2(int2(spvSMod(_13060, _14154), _13060 / _14154)), 0) * 255.0) + float4(0.5));
                    float4 _13067 = float4(((((as_type<float>(((_13275.x | (_13275.y << 8u)) | (_13275.z << 16u)) | (_13275.w << 24u)) * _23802.x) + (as_type<float>(((_13322.x | (_13322.y << 8u)) | (_13322.z << 16u)) | (_13322.w << 24u)) * _23802.y)) + (as_type<float>(((_13369.x | (_13369.y << 8u)) | (_13369.z << 16u)) | (_13369.w << 24u)) * _23802.z)) + (as_type<float>(((_13416.x | (_13416.y << 8u)) | (_13416.z << 16u)) | (_13416.w << 24u)) * _12929)) + as_type<float>(((_13463.x | (_13463.y << 8u)) | (_13463.z << 16u)) | (_13463.w << 24u)), ((((as_type<float>(((_13510.x | (_13510.y << 8u)) | (_13510.z << 16u)) | (_13510.w << 24u)) * _23802.x) + (as_type<float>(((_13557.x | (_13557.y << 8u)) | (_13557.z << 16u)) | (_13557.w << 24u)) * _23802.y)) + (as_type<float>(((_13604.x | (_13604.y << 8u)) | (_13604.z << 16u)) | (_13604.w << 24u)) * _23802.z)) + (as_type<float>(((_13651.x | (_13651.y << 8u)) | (_13651.z << 16u)) | (_13651.w << 24u)) * _12929)) + as_type<float>(((_13698.x | (_13698.y << 8u)) | (_13698.z << 16u)) | (_13698.w << 24u)), ((((as_type<float>(((_13745.x | (_13745.y << 8u)) | (_13745.z << 16u)) | (_13745.w << 24u)) * _23802.x) + (as_type<float>(((_13792.x | (_13792.y << 8u)) | (_13792.z << 16u)) | (_13792.w << 24u)) * _23802.y)) + (as_type<float>(((_13839.x | (_13839.y << 8u)) | (_13839.z << 16u)) | (_13839.w << 24u)) * _23802.z)) + (as_type<float>(((_13886.x | (_13886.y << 8u)) | (_13886.z << 16u)) | (_13886.w << 24u)) * _12929)) + as_type<float>(((_13933.x | (_13933.y << 8u)) | (_13933.z << 16u)) | (_13933.w << 24u)), ((((as_type<float>(((_13980.x | (_13980.y << 8u)) | (_13980.z << 16u)) | (_13980.w << 24u)) * _23802.x) + (as_type<float>(((_14027.x | (_14027.y << 8u)) | (_14027.z << 16u)) | (_14027.w << 24u)) * _23802.y)) + (as_type<float>(((_14074.x | (_14074.y << 8u)) | (_14074.z << 16u)) | (_14074.w << 24u)) * _23802.z)) + (as_type<float>(((_14121.x | (_14121.y << 8u)) | (_14121.z << 16u)) | (_14121.w << 24u)) * _12929)) + as_type<float>(((_14168.x | (_14168.y << 8u)) | (_14168.z << 16u)) | (_14168.w << 24u)));
                    float4 _13070 = fast::clamp(_13067, float4(0.0), float4(1.0));
                    float _13074 = _13070.w;
                    _23803 = float4(_13070.xyz * _13074, _13074);
                    break;
                } while(false);
                _23804 = _23803;
            }
            else
            {
                float2 _1998 = mix(_12629.xy, _12629.zw, _1916 / _1975);
                float4 _14202 = _1159.sample(_1159Smplr, _1998);
                float _14203 = _14202.x;
                float4 _14206 = _1378.sample(_1378Smplr, _1998);
                float _14210 = _14206.x - 0.5;
                float _14213 = _14206.y - 0.5;
                int _14215 = in.m_660 + 18;
                int2 _14380 = int2(_278.get_width(), _278.get_height());
                int _14381 = _14380.x;
                uint4 _14395 = uint4((_278.read(uint2(int2(spvSMod(_14215, _14381), _14215 / _14381)), 0) * 255.0) + float4(0.5));
                float _23742;
                float _23743;
                float _23744;
                if (as_type<float>(((_14395.x | (_14395.y << 8u)) | (_14395.z << 16u)) | (_14395.w << 24u)) > 0.5)
                {
                    _23744 = _14210 * 1.13839280605316162109375;
                    _23743 = _14213 * 1.13839280605316162109375;
                    _23742 = (_14203 - 0.062745101749897003173828125) * 1.16438353061676025390625;
                }
                else
                {
                    _23744 = _14210;
                    _23743 = _14213;
                    _23742 = _14203;
                }
                int _14228 = in.m_660 + 19;
                int2 _14427 = int2(_278.get_width(), _278.get_height());
                int _14428 = _14427.x;
                uint4 _14442 = uint4((_278.read(uint2(int2(spvSMod(_14228, _14428), _14228 / _14428)), 0) * 255.0) + float4(0.5));
                float _14401 = as_type<float>(((_14442.x | (_14442.y << 8u)) | (_14442.z << 16u)) | (_14442.w << 24u));
                int _14231 = in.m_660 + 20;
                int2 _14474 = int2(_278.get_width(), _278.get_height());
                int _14475 = _14474.x;
                uint4 _14489 = uint4((_278.read(uint2(int2(spvSMod(_14231, _14475), _14231 / _14475)), 0) * 255.0) + float4(0.5));
                float _14448 = as_type<float>(((_14489.x | (_14489.y << 8u)) | (_14489.z << 16u)) | (_14489.w << 24u));
                float _14234 = 1.0 - _14401;
                float _14236 = _14234 - _14448;
                float _14243 = _23742 + ((2.0 * _14234) * _23743);
                float _14248 = 1.0 - _14448;
                float _14264 = (_23742 - ((((2.0 * _14448) * _14248) / _14236) * _23744)) - ((((2.0 * _14401) * _14234) / _14236) * _23743);
                float _14271 = _23742 + ((2.0 * _14248) * _23744);
                int _14273 = in.m_660 + 21;
                int2 _14521 = int2(_278.get_width(), _278.get_height());
                int _14522 = _14521.x;
                uint4 _14536 = uint4((_278.read(uint2(int2(spvSMod(_14273, _14522), _14273 / _14522)), 0) * 255.0) + float4(0.5));
                float _14495 = as_type<float>(((_14536.x | (_14536.y << 8u)) | (_14536.z << 16u)) | (_14536.w << 24u));
                float _23775;
                float _23789;
                float _23798;
                if ((_14495 > 1.5) && (_14495 < 2.5))
                {
                    float _14554 = powr(fast::clamp(_14243, 0.0, 1.0), 0.0126833133399486541748046875);
                    float _14570 = powr(fast::max(_14554 - 0.8359375, 0.0) / fast::max(18.8515625 - (18.6875 * _14554), 9.9999999747524270787835121154785e-07), 6.277394771575927734375) * 0.100000001490116119384765625;
                    float _14584 = fast::clamp(_14570 / (1.0 + _14570), 0.0, 1.0);
                    float _23769;
                    if (_14584 <= 0.003130800090730190277099609375)
                    {
                        _23769 = _14584 * 12.9200000762939453125;
                    }
                    else
                    {
                        _23769 = (1.05499994754791259765625 * powr(_14584, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                    }
                    float _14614 = powr(fast::clamp(_14264, 0.0, 1.0), 0.0126833133399486541748046875);
                    float _14630 = powr(fast::max(_14614 - 0.8359375, 0.0) / fast::max(18.8515625 - (18.6875 * _14614), 9.9999999747524270787835121154785e-07), 6.277394771575927734375) * 0.100000001490116119384765625;
                    float _14644 = fast::clamp(_14630 / (1.0 + _14630), 0.0, 1.0);
                    float _23771;
                    if (_14644 <= 0.003130800090730190277099609375)
                    {
                        _23771 = _14644 * 12.9200000762939453125;
                    }
                    else
                    {
                        _23771 = (1.05499994754791259765625 * powr(_14644, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                    }
                    float _14674 = powr(fast::clamp(_14271, 0.0, 1.0), 0.0126833133399486541748046875);
                    float _14690 = powr(fast::max(_14674 - 0.8359375, 0.0) / fast::max(18.8515625 - (18.6875 * _14674), 9.9999999747524270787835121154785e-07), 6.277394771575927734375) * 0.100000001490116119384765625;
                    float _14704 = fast::clamp(_14690 / (1.0 + _14690), 0.0, 1.0);
                    float _23774;
                    if (_14704 <= 0.003130800090730190277099609375)
                    {
                        _23774 = _14704 * 12.9200000762939453125;
                    }
                    else
                    {
                        _23774 = (1.05499994754791259765625 * powr(_14704, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                    }
                    _23798 = _23774;
                    _23789 = _23771;
                    _23775 = _23769;
                }
                else
                {
                    float _23778;
                    float _23791;
                    float _23799;
                    if (_14495 > 2.5)
                    {
                        float _14728 = fast::clamp(_14243, 0.0, 1.0);
                        float _23757;
                        if (_14728 <= 0.5)
                        {
                            _23757 = (_14728 * _14728) * 0.3333333432674407958984375;
                        }
                        else
                        {
                            _23757 = (exp((_14728 - 0.559910714626312255859375) * 5.591816425323486328125) + 0.28466892242431640625) * 0.083333335816860198974609375;
                        }
                        float _14749 = _23757 * 2.0;
                        float _14763 = fast::clamp(_14749 / (1.0 + _14749), 0.0, 1.0);
                        float _23758;
                        if (_14763 <= 0.003130800090730190277099609375)
                        {
                            _23758 = _14763 * 12.9200000762939453125;
                        }
                        else
                        {
                            _23758 = (1.05499994754791259765625 * powr(_14763, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                        }
                        float _14787 = fast::clamp(_14264, 0.0, 1.0);
                        float _23761;
                        if (_14787 <= 0.5)
                        {
                            _23761 = (_14787 * _14787) * 0.3333333432674407958984375;
                        }
                        else
                        {
                            _23761 = (exp((_14787 - 0.559910714626312255859375) * 5.591816425323486328125) + 0.28466892242431640625) * 0.083333335816860198974609375;
                        }
                        float _14808 = _23761 * 2.0;
                        float _14822 = fast::clamp(_14808 / (1.0 + _14808), 0.0, 1.0);
                        float _23762;
                        if (_14822 <= 0.003130800090730190277099609375)
                        {
                            _23762 = _14822 * 12.9200000762939453125;
                        }
                        else
                        {
                            _23762 = (1.05499994754791259765625 * powr(_14822, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                        }
                        float _14846 = fast::clamp(_14271, 0.0, 1.0);
                        float _23767;
                        if (_14846 <= 0.5)
                        {
                            _23767 = (_14846 * _14846) * 0.3333333432674407958984375;
                        }
                        else
                        {
                            _23767 = (exp((_14846 - 0.559910714626312255859375) * 5.591816425323486328125) + 0.28466892242431640625) * 0.083333335816860198974609375;
                        }
                        float _14867 = _23767 * 2.0;
                        float _14881 = fast::clamp(_14867 / (1.0 + _14867), 0.0, 1.0);
                        float _23768;
                        if (_14881 <= 0.003130800090730190277099609375)
                        {
                            _23768 = _14881 * 12.9200000762939453125;
                        }
                        else
                        {
                            _23768 = (1.05499994754791259765625 * powr(_14881, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                        }
                        _23799 = _23768;
                        _23791 = _23762;
                        _23778 = _23758;
                    }
                    else
                    {
                        float _23783;
                        float _23794;
                        float _23800;
                        if (_14495 > 0.5)
                        {
                            float _14899 = fast::clamp(_14243, 0.0, 1.0);
                            float _23751;
                            if (_14899 <= 0.003130800090730190277099609375)
                            {
                                _23751 = _14899 * 12.9200000762939453125;
                            }
                            else
                            {
                                _23751 = (1.05499994754791259765625 * powr(_14899, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                            }
                            float _14917 = fast::clamp(_14264, 0.0, 1.0);
                            float _23753;
                            if (_14917 <= 0.003130800090730190277099609375)
                            {
                                _23753 = _14917 * 12.9200000762939453125;
                            }
                            else
                            {
                                _23753 = (1.05499994754791259765625 * powr(_14917, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                            }
                            float _14935 = fast::clamp(_14271, 0.0, 1.0);
                            float _23756;
                            if (_14935 <= 0.003130800090730190277099609375)
                            {
                                _23756 = _14935 * 12.9200000762939453125;
                            }
                            else
                            {
                                _23756 = (1.05499994754791259765625 * powr(_14935, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                            }
                            _23800 = _23756;
                            _23794 = _23753;
                            _23783 = _23751;
                        }
                        else
                        {
                            bool _14311 = abs(_14401 - 0.2626999914646148681640625) < 0.001000000047497451305389404296875;
                            bool _14318;
                            if (_14311)
                            {
                                _14318 = abs(_14448 - 0.0593000017106533050537109375) < 0.001000000047497451305389404296875;
                            }
                            else
                            {
                                _14318 = _14311;
                            }
                            float _23786;
                            float _23796;
                            float _23801;
                            if (_14318)
                            {
                                float3 _14954 = fast::clamp(float3(_14243, _14264, _14271), float3(0.0), float3(1.0));
                                float _14956 = _14954.x;
                                float _14959 = _14954.y;
                                float _14963 = _14954.z;
                                float _14994 = fast::clamp(((1.660500049591064453125 * _14956) - (0.5875999927520751953125 * _14959)) - (0.072800002992153167724609375 * _14963), 0.0, 1.0);
                                float _23748;
                                if (_14994 <= 0.003130800090730190277099609375)
                                {
                                    _23748 = _14994 * 12.9200000762939453125;
                                }
                                else
                                {
                                    _23748 = (1.05499994754791259765625 * powr(_14994, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                                }
                                float _15012 = fast::clamp((((-0.124600000679492950439453125) * _14956) + (1.1328999996185302734375 * _14959)) - (0.008299999870359897613525390625 * _14963), 0.0, 1.0);
                                float _23749;
                                if (_15012 <= 0.003130800090730190277099609375)
                                {
                                    _23749 = _15012 * 12.9200000762939453125;
                                }
                                else
                                {
                                    _23749 = (1.05499994754791259765625 * powr(_15012, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                                }
                                float _15030 = fast::clamp((((-0.01820000074803829193115234375) * _14956) - (0.100599996745586395263671875 * _14959)) + (1.1187000274658203125 * _14963), 0.0, 1.0);
                                float _23750;
                                if (_15030 <= 0.003130800090730190277099609375)
                                {
                                    _23750 = _15030 * 12.9200000762939453125;
                                }
                                else
                                {
                                    _23750 = (1.05499994754791259765625 * powr(_15030, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                                }
                                _23801 = _23750;
                                _23796 = _23749;
                                _23786 = _23748;
                            }
                            else
                            {
                                _23801 = _14271;
                                _23796 = _14264;
                                _23786 = _14243;
                            }
                            _23800 = _23801;
                            _23794 = _23796;
                            _23783 = _23786;
                        }
                        _23799 = _23800;
                        _23791 = _23794;
                        _23778 = _23783;
                    }
                    _23798 = _23799;
                    _23789 = _23791;
                    _23775 = _23778;
                }
                _23804 = float4(fast::clamp(float3(_23775, _23789, _23798), float3(0.0), float3(1.0)), 1.0);
            }
            float4 _23863;
            if (_1888)
            {
                _23863 = _23741 * _23804;
            }
            else
            {
                if (!_1890)
                {
                    int _2025 = in.m_660 + 3;
                    int2 _15074 = int2(_278.get_width(), _278.get_height());
                    int _15075 = _15074.x;
                    uint4 _15089 = uint4((_278.read(uint2(int2(spvSMod(_2025, _15075), _2025 / _15075)), 0) * 255.0) + float4(0.5));
                    float _2029 = as_type<float>(((_15089.x | (_15089.y << 8u)) | (_15089.z << 16u)) | (_15089.w << 24u)) * _1947;
                    out.m_1656 = float4((_23741.xyz * _23804.xyz) * _2029, (_23741.w * _23804.w) * _2029);
                    break;
                }
                float4 _22909 = _23741;
                _22909.w = _23741.w * _23804.w;
                _23863 = _22909;
            }
            int _2054 = in.m_660 + 3;
            int2 _15121 = int2(_278.get_width(), _278.get_height());
            int _15122 = _15121.x;
            uint4 _15136 = uint4((_278.read(uint2(int2(spvSMod(_2054, _15122), _2054 / _15122)), 0) * 255.0) + float4(0.5));
            out.m_1656 = float4(_23863.xyz, (_23863.w * as_type<float>(((_15136.x | (_15136.y << 8u)) | (_15136.z << 16u)) | (_15136.w << 24u))) * _1947);
            break;
        }
        float _23409;
        _23409 = 0.0;
        bool _23573;
        float _24065;
        bool _23576;
        for (int _23408 = 0; _23408 < 4; _23576 = _23573, _23409 = _24065, _23408++)
        {
            float2 _2087 = in.m_491 + ((float2(float(_23408 & 1), float(_23408 >> 1)) * 0.5) - float2(0.25));
            bool _23602;
            do
            {
                do
                {
                    int _15351 = in.m_660 + 1;
                    int2 _15500 = int2(_278.get_width(), _278.get_height());
                    int _15501 = _15500.x;
                    uint4 _15515 = uint4((_278.read(uint2(int2(spvSMod(_15351, _15501), _15351 / _15501)), 0) * 255.0) + float4(0.5));
                    int _15353 = int(((_15515.x | (_15515.y << 8u)) | (_15515.z << 16u)) | (_15515.w << 24u));
                    bool _23563;
                    bool _23574;
                    int _23547 = _15353;
                    for (;;)
                    {
                        if (_23547 != 0)
                        {
                            int _15360 = _23547 + 2;
                            int2 _15578 = int2(_278.get_width(), _278.get_height());
                            int _15579 = _15578.x;
                            uint4 _15593 = uint4((_278.read(uint2(int2(spvSMod(_15360, _15579), _15360 / _15579)), 0) * 255.0) + float4(0.5));
                            int _15544 = _23547 + 3;
                            int2 _15625 = int2(_278.get_width(), _278.get_height());
                            int _15626 = _15625.x;
                            uint4 _15640 = uint4((_278.read(uint2(int2(spvSMod(_15544, _15626), _15544 / _15626)), 0) * 255.0) + float4(0.5));
                            int _15527 = _23547 + 4;
                            int2 _15682 = int2(_278.get_width(), _278.get_height());
                            int _15683 = _15682.x;
                            uint4 _15697 = uint4((_278.read(uint2(int2(spvSMod(_15527, _15683), _15527 / _15683)), 0) * 255.0) + float4(0.5));
                            int _15648 = _23547 + 5;
                            int2 _15729 = int2(_278.get_width(), _278.get_height());
                            int _15730 = _15729.x;
                            uint4 _15744 = uint4((_278.read(uint2(int2(spvSMod(_15648, _15730), _15648 / _15730)), 0) * 255.0) + float4(0.5));
                            int _15534 = _23547 + 6;
                            int2 _15786 = int2(_278.get_width(), _278.get_height());
                            int _15787 = _15786.x;
                            uint4 _15801 = uint4((_278.read(uint2(int2(spvSMod(_15534, _15787), _15534 / _15787)), 0) * 255.0) + float4(0.5));
                            int _15752 = _23547 + 7;
                            int2 _15833 = int2(_278.get_width(), _278.get_height());
                            int _15834 = _15833.x;
                            uint4 _15848 = uint4((_278.read(uint2(int2(spvSMod(_15752, _15834), _15752 / _15834)), 0) * 255.0) + float4(0.5));
                            float2 _15536 = ((float2(as_type<float>(((_15593.x | (_15593.y << 8u)) | (_15593.z << 16u)) | (_15593.w << 24u)), as_type<float>(((_15640.x | (_15640.y << 8u)) | (_15640.z << 16u)) | (_15640.w << 24u))) * _2087.x) + (float2(as_type<float>(((_15697.x | (_15697.y << 8u)) | (_15697.z << 16u)) | (_15697.w << 24u)), as_type<float>(((_15744.x | (_15744.y << 8u)) | (_15744.z << 16u)) | (_15744.w << 24u))) * _2087.y)) + float2(as_type<float>(((_15801.x | (_15801.y << 8u)) | (_15801.z << 16u)) | (_15801.w << 24u)), as_type<float>(((_15848.x | (_15848.y << 8u)) | (_15848.z << 16u)) | (_15848.w << 24u)));
                            int _15364 = _23547 + 1;
                            int2 _15874 = int2(_278.get_width(), _278.get_height());
                            int _15875 = _15874.x;
                            uint4 _15889 = uint4((_278.read(uint2(int2(spvSMod(_15364, _15875), _15364 / _15875)), 0) * 255.0) + float4(0.5));
                            if (int(((_15889.x | (_15889.y << 8u)) | (_15889.z << 16u)) | (_15889.w << 24u)) == 1)
                            {
                                int _15370 = _23547 + 9;
                                int2 _15915 = int2(_278.get_width(), _278.get_height());
                                int _15916 = _15915.x;
                                uint4 _15930 = uint4((_278.read(uint2(int2(spvSMod(_15370, _15916), _15370 / _15916)), 0) * 255.0) + float4(0.5));
                                int _15372 = int(((_15930.x | (_15930.y << 8u)) | (_15930.z << 16u)) | (_15930.w << 24u));
                                int _15374 = _23547 + 10;
                                int _23554;
                                _23554 = 0;
                                int _24068;
                                for (int _23552 = _15374; _23552 < (_15374 + (_15372 * 4)); _23554 = _24068, _23552 += 4)
                                {
                                    int2 _15986 = int2(_278.get_width(), _278.get_height());
                                    int _15987 = _15986.x;
                                    uint4 _16001 = uint4((_278.read(uint2(int2(spvSMod(_23552, _15987), _23552 / _15987)), 0) * 255.0) + float4(0.5));
                                    float _15960 = as_type<float>(((_16001.x | (_16001.y << 8u)) | (_16001.z << 16u)) | (_16001.w << 24u));
                                    int _15952 = _23552 + 1;
                                    int2 _16033 = int2(_278.get_width(), _278.get_height());
                                    int _16034 = _16033.x;
                                    uint4 _16048 = uint4((_278.read(uint2(int2(spvSMod(_15952, _16034), _15952 / _16034)), 0) * 255.0) + float4(0.5));
                                    float _16007 = as_type<float>(((_16048.x | (_16048.y << 8u)) | (_16048.z << 16u)) | (_16048.w << 24u));
                                    int _15938 = _23552 + 2;
                                    int2 _16090 = int2(_278.get_width(), _278.get_height());
                                    int _16091 = _16090.x;
                                    uint4 _16105 = uint4((_278.read(uint2(int2(spvSMod(_15938, _16091), _15938 / _16091)), 0) * 255.0) + float4(0.5));
                                    int _16056 = _23552 + 3;
                                    int2 _16137 = int2(_278.get_width(), _278.get_height());
                                    int _16138 = _16137.x;
                                    uint4 _16152 = uint4((_278.read(uint2(int2(spvSMod(_16056, _16138), _16056 / _16138)), 0) * 255.0) + float4(0.5));
                                    float _16111 = as_type<float>(((_16152.x | (_16152.y << 8u)) | (_16152.z << 16u)) | (_16152.w << 24u));
                                    bool _15397 = (_16007 <= _15536.y) != (_16111 <= _15536.y);
                                    bool _15423;
                                    if (_15397)
                                    {
                                        _15423 = (_15960 + (((_15536.y - _16007) * (as_type<float>(((_16105.x | (_16105.y << 8u)) | (_16105.z << 16u)) | (_16105.w << 24u)) - _15960)) / (_16111 - _16007))) > _15536.x;
                                    }
                                    else
                                    {
                                        _15423 = _15397;
                                    }
                                    if (_15423)
                                    {
                                        _24068 = _23554 + ((_16111 > _16007) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _24068 = _23554;
                                    }
                                }
                                int _15439 = _23547 + 8;
                                int2 _16178 = int2(_278.get_width(), _278.get_height());
                                int _16179 = _16178.x;
                                uint4 _16193 = uint4((_278.read(uint2(int2(spvSMod(_15439, _16179), _15439 / _16179)), 0) * 255.0) + float4(0.5));
                                bool _23555;
                                if ((((_16193.x | (_16193.y << 8u)) | (_16193.z << 16u)) | (_16193.w << 24u)) == 0u)
                                {
                                    _23555 = _23554 == 0;
                                }
                                else
                                {
                                    _23555 = (_23554 & 1) == 0;
                                }
                                if (_23555)
                                {
                                    _23574 = false;
                                    _23563 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _15455 = _23547 + 8;
                                int2 _16249 = int2(_278.get_width(), _278.get_height());
                                int _16250 = _16249.x;
                                uint4 _16264 = uint4((_278.read(uint2(int2(spvSMod(_15455, _16250), _15455 / _16250)), 0) * 255.0) + float4(0.5));
                                int _16215 = _23547 + 9;
                                int2 _16296 = int2(_278.get_width(), _278.get_height());
                                int _16297 = _16296.x;
                                uint4 _16311 = uint4((_278.read(uint2(int2(spvSMod(_16215, _16297), _16215 / _16297)), 0) * 255.0) + float4(0.5));
                                int _16201 = _23547 + 10;
                                int2 _16353 = int2(_278.get_width(), _278.get_height());
                                int _16354 = _16353.x;
                                uint4 _16368 = uint4((_278.read(uint2(int2(spvSMod(_16201, _16354), _16201 / _16354)), 0) * 255.0) + float4(0.5));
                                int _16319 = _23547 + 11;
                                int2 _16400 = int2(_278.get_width(), _278.get_height());
                                int _16401 = _16400.x;
                                uint4 _16415 = uint4((_278.read(uint2(int2(spvSMod(_16319, _16401), _16319 / _16401)), 0) * 255.0) + float4(0.5));
                                float4 _16207 = float4(as_type<float>(((_16264.x | (_16264.y << 8u)) | (_16264.z << 16u)) | (_16264.w << 24u)), as_type<float>(((_16311.x | (_16311.y << 8u)) | (_16311.z << 16u)) | (_16311.w << 24u)), as_type<float>(((_16368.x | (_16368.y << 8u)) | (_16368.z << 16u)) | (_16368.w << 24u)), as_type<float>(((_16415.x | (_16415.y << 8u)) | (_16415.z << 16u)) | (_16415.w << 24u)));
                                int _15458 = _23547 + 12;
                                int2 _16471 = int2(_278.get_width(), _278.get_height());
                                int _16472 = _16471.x;
                                uint4 _16486 = uint4((_278.read(uint2(int2(spvSMod(_15458, _16472), _15458 / _16472)), 0) * 255.0) + float4(0.5));
                                int _16437 = _23547 + 13;
                                int2 _16518 = int2(_278.get_width(), _278.get_height());
                                int _16519 = _16518.x;
                                uint4 _16533 = uint4((_278.read(uint2(int2(spvSMod(_16437, _16519), _16437 / _16519)), 0) * 255.0) + float4(0.5));
                                int _16423 = _23547 + 14;
                                int2 _16575 = int2(_278.get_width(), _278.get_height());
                                int _16576 = _16575.x;
                                uint4 _16590 = uint4((_278.read(uint2(int2(spvSMod(_16423, _16576), _16423 / _16576)), 0) * 255.0) + float4(0.5));
                                int _16541 = _23547 + 15;
                                int2 _16622 = int2(_278.get_width(), _278.get_height());
                                int _16623 = _16622.x;
                                uint4 _16637 = uint4((_278.read(uint2(int2(spvSMod(_16541, _16623), _16541 / _16623)), 0) * 255.0) + float4(0.5));
                                bool _23551;
                                do
                                {
                                    bool _16654 = any(_15536 < _16207.xy);
                                    bool _16663;
                                    if (!_16654)
                                    {
                                        _16663 = any(_15536 >= _16207.zw);
                                    }
                                    else
                                    {
                                        _16663 = _16654;
                                    }
                                    if (_16663)
                                    {
                                        _23551 = false;
                                        break;
                                    }
                                    float2 _16671 = (_16207.zw - _16207.xy) * 0.5;
                                    float2 _16677 = _15536 - (_16207.xy + _16671);
                                    float _23550;
                                    if (_16677.y < 0.0)
                                    {
                                        _23550 = (_16677.x < 0.0) ? as_type<float>(((_16486.x | (_16486.y << 8u)) | (_16486.z << 16u)) | (_16486.w << 24u)) : as_type<float>(((_16533.x | (_16533.y << 8u)) | (_16533.z << 16u)) | (_16533.w << 24u));
                                    }
                                    else
                                    {
                                        _23550 = (_16677.x < 0.0) ? as_type<float>(((_16637.x | (_16637.y << 8u)) | (_16637.z << 16u)) | (_16637.w << 24u)) : as_type<float>(((_16590.x | (_16590.y << 8u)) | (_16590.z << 16u)) | (_16590.w << 24u));
                                    }
                                    float2 _16715 = fast::max((abs(_16677) - _16671) + float2(_23550), float2(0.0));
                                    _23551 = dot(_16715, _16715) <= (_23550 * _23550);
                                    break;
                                } while(false);
                                if (!_23551)
                                {
                                    _23574 = false;
                                    _23563 = true;
                                    break;
                                }
                            }
                            int2 _16750 = int2(_278.get_width(), _278.get_height());
                            int _16751 = _16750.x;
                            uint4 _16765 = uint4((_278.read(uint2(int2(spvSMod(_23547, _16751), _23547 / _16751)), 0) * 255.0) + float4(0.5));
                            _23547 = int(((_16765.x | (_16765.y << 8u)) | (_16765.z << 16u)) | (_16765.w << 24u));
                            continue;
                        }
                        else
                        {
                            _23574 = _23576;
                            _23563 = false;
                            break;
                        }
                    }
                    if (_23563)
                    {
                        _23573 = _23574;
                        break;
                    }
                    _23573 = true;
                    break;
                } while(false);
                if (!_23573)
                {
                    _23602 = false;
                    break;
                }
                int _15172 = in.m_660 + 4;
                int2 _16828 = int2(_278.get_width(), _278.get_height());
                int _16829 = _16828.x;
                uint4 _16843 = uint4((_278.read(uint2(int2(spvSMod(_15172, _16829), _15172 / _16829)), 0) * 255.0) + float4(0.5));
                int _16794 = in.m_660 + 5;
                int2 _16875 = int2(_278.get_width(), _278.get_height());
                int _16876 = _16875.x;
                uint4 _16890 = uint4((_278.read(uint2(int2(spvSMod(_16794, _16876), _16794 / _16876)), 0) * 255.0) + float4(0.5));
                int _16777 = in.m_660 + 6;
                int2 _16932 = int2(_278.get_width(), _278.get_height());
                int _16933 = _16932.x;
                uint4 _16947 = uint4((_278.read(uint2(int2(spvSMod(_16777, _16933), _16777 / _16933)), 0) * 255.0) + float4(0.5));
                int _16898 = in.m_660 + 7;
                int2 _16979 = int2(_278.get_width(), _278.get_height());
                int _16980 = _16979.x;
                uint4 _16994 = uint4((_278.read(uint2(int2(spvSMod(_16898, _16980), _16898 / _16980)), 0) * 255.0) + float4(0.5));
                int _16784 = in.m_660 + 8;
                int2 _17036 = int2(_278.get_width(), _278.get_height());
                int _17037 = _17036.x;
                uint4 _17051 = uint4((_278.read(uint2(int2(spvSMod(_16784, _17037), _16784 / _17037)), 0) * 255.0) + float4(0.5));
                int _17002 = in.m_660 + 9;
                int2 _17083 = int2(_278.get_width(), _278.get_height());
                int _17084 = _17083.x;
                uint4 _17098 = uint4((_278.read(uint2(int2(spvSMod(_17002, _17084), _17002 / _17084)), 0) * 255.0) + float4(0.5));
                float2 _16786 = ((float2(as_type<float>(((_16843.x | (_16843.y << 8u)) | (_16843.z << 16u)) | (_16843.w << 24u)), as_type<float>(((_16890.x | (_16890.y << 8u)) | (_16890.z << 16u)) | (_16890.w << 24u))) * _2087.x) + (float2(as_type<float>(((_16947.x | (_16947.y << 8u)) | (_16947.z << 16u)) | (_16947.w << 24u)), as_type<float>(((_16994.x | (_16994.y << 8u)) | (_16994.z << 16u)) | (_16994.w << 24u))) * _2087.y)) + float2(as_type<float>(((_17051.x | (_17051.y << 8u)) | (_17051.z << 16u)) | (_17051.w << 24u)), as_type<float>(((_17098.x | (_17098.y << 8u)) | (_17098.z << 16u)) | (_17098.w << 24u)));
                int2 _17154 = int2(_278.get_width(), _278.get_height());
                int _17155 = _17154.x;
                uint4 _17169 = uint4((_278.read(uint2(int2(spvSMod(_1662, _17155), _1662 / _17155)), 0) * 255.0) + float4(0.5));
                int _17120 = in.m_660 + 11;
                int2 _17201 = int2(_278.get_width(), _278.get_height());
                int _17202 = _17201.x;
                uint4 _17216 = uint4((_278.read(uint2(int2(spvSMod(_17120, _17202), _17120 / _17202)), 0) * 255.0) + float4(0.5));
                int _17106 = in.m_660 + 12;
                int2 _17258 = int2(_278.get_width(), _278.get_height());
                int _17259 = _17258.x;
                uint4 _17273 = uint4((_278.read(uint2(int2(spvSMod(_17106, _17259), _17106 / _17259)), 0) * 255.0) + float4(0.5));
                int _17224 = in.m_660 + 13;
                int2 _17305 = int2(_278.get_width(), _278.get_height());
                int _17306 = _17305.x;
                uint4 _17320 = uint4((_278.read(uint2(int2(spvSMod(_17224, _17306), _17224 / _17306)), 0) * 255.0) + float4(0.5));
                float4 _17112 = float4(as_type<float>(((_17169.x | (_17169.y << 8u)) | (_17169.z << 16u)) | (_17169.w << 24u)), as_type<float>(((_17216.x | (_17216.y << 8u)) | (_17216.z << 16u)) | (_17216.w << 24u)), as_type<float>(((_17273.x | (_17273.y << 8u)) | (_17273.z << 16u)) | (_17273.w << 24u)), as_type<float>(((_17320.x | (_17320.y << 8u)) | (_17320.z << 16u)) | (_17320.w << 24u)));
                if (_1567 == 3)
                {
                    int _15181 = in.m_660 + 16;
                    int _15183 = in.m_660 + 14;
                    int2 _17346 = int2(_278.get_width(), _278.get_height());
                    int _17347 = _17346.x;
                    uint4 _17361 = uint4((_278.read(uint2(int2(spvSMod(_15183, _17347), _15183 / _17347)), 0) * 255.0) + float4(0.5));
                    int _15187 = _15181 + (int(((_17361.x | (_17361.y << 8u)) | (_17361.z << 16u)) | (_17361.w << 24u)) * 4);
                    int _23597;
                    _23597 = 0;
                    int _24090;
                    for (int _23596 = _15181; _23596 < _15187; _23597 = _24090, _23596 += 4)
                    {
                        int2 _17417 = int2(_278.get_width(), _278.get_height());
                        int _17418 = _17417.x;
                        uint4 _17432 = uint4((_278.read(uint2(int2(spvSMod(_23596, _17418), _23596 / _17418)), 0) * 255.0) + float4(0.5));
                        float _17391 = as_type<float>(((_17432.x | (_17432.y << 8u)) | (_17432.z << 16u)) | (_17432.w << 24u));
                        int _17383 = _23596 + 1;
                        int2 _17464 = int2(_278.get_width(), _278.get_height());
                        int _17465 = _17464.x;
                        uint4 _17479 = uint4((_278.read(uint2(int2(spvSMod(_17383, _17465), _17383 / _17465)), 0) * 255.0) + float4(0.5));
                        float _17438 = as_type<float>(((_17479.x | (_17479.y << 8u)) | (_17479.z << 16u)) | (_17479.w << 24u));
                        int _17369 = _23596 + 2;
                        int2 _17521 = int2(_278.get_width(), _278.get_height());
                        int _17522 = _17521.x;
                        uint4 _17536 = uint4((_278.read(uint2(int2(spvSMod(_17369, _17522), _17369 / _17522)), 0) * 255.0) + float4(0.5));
                        int _17487 = _23596 + 3;
                        int2 _17568 = int2(_278.get_width(), _278.get_height());
                        int _17569 = _17568.x;
                        uint4 _17583 = uint4((_278.read(uint2(int2(spvSMod(_17487, _17569), _17487 / _17569)), 0) * 255.0) + float4(0.5));
                        float _17542 = as_type<float>(((_17583.x | (_17583.y << 8u)) | (_17583.z << 16u)) | (_17583.w << 24u));
                        bool _15208 = (_17438 <= _16786.y) != (_17542 <= _16786.y);
                        bool _15234;
                        if (_15208)
                        {
                            _15234 = (_17391 + (((_16786.y - _17438) * (as_type<float>(((_17536.x | (_17536.y << 8u)) | (_17536.z << 16u)) | (_17536.w << 24u)) - _17391)) / (_17542 - _17438))) > _16786.x;
                        }
                        else
                        {
                            _15234 = _15208;
                        }
                        if (_15234)
                        {
                            _24090 = _23597 + ((_17542 > _17438) ? 1 : (-1));
                        }
                        else
                        {
                            _24090 = _23597;
                        }
                    }
                    int _15250 = in.m_660 + 15;
                    int2 _17609 = int2(_278.get_width(), _278.get_height());
                    int _17610 = _17609.x;
                    uint4 _17624 = uint4((_278.read(uint2(int2(spvSMod(_15250, _17610), _15250 / _17610)), 0) * 255.0) + float4(0.5));
                    bool _23598;
                    if ((((_17624.x | (_17624.y << 8u)) | (_17624.z << 16u)) | (_17624.w << 24u)) == 0u)
                    {
                        _23598 = _23597 != 0;
                    }
                    else
                    {
                        _23598 = (_23597 & 1) != 0;
                    }
                    _23602 = _23598;
                    break;
                }
                if (_1894 || _1569)
                {
                    bool _15279 = all(_16786 >= _17112.xy);
                    bool _15287;
                    if (_15279)
                    {
                        _15287 = all(_16786 < _17112.zw);
                    }
                    else
                    {
                        _15287 = _15279;
                    }
                    _23602 = _15287;
                    break;
                }
                int _15290 = in.m_660 + 14;
                int2 _17680 = int2(_278.get_width(), _278.get_height());
                int _17681 = _17680.x;
                uint4 _17695 = uint4((_278.read(uint2(int2(spvSMod(_15290, _17681), _15290 / _17681)), 0) * 255.0) + float4(0.5));
                float _17654 = as_type<float>(((_17695.x | (_17695.y << 8u)) | (_17695.z << 16u)) | (_17695.w << 24u));
                int _17646 = in.m_660 + 15;
                int2 _17727 = int2(_278.get_width(), _278.get_height());
                int _17728 = _17727.x;
                uint4 _17742 = uint4((_278.read(uint2(int2(spvSMod(_17646, _17728), _17646 / _17728)), 0) * 255.0) + float4(0.5));
                float _17701 = as_type<float>(((_17742.x | (_17742.y << 8u)) | (_17742.z << 16u)) | (_17742.w << 24u));
                int _17632 = in.m_660 + 16;
                int2 _17784 = int2(_278.get_width(), _278.get_height());
                int _17785 = _17784.x;
                uint4 _17799 = uint4((_278.read(uint2(int2(spvSMod(_17632, _17785), _17632 / _17785)), 0) * 255.0) + float4(0.5));
                float _17758 = as_type<float>(((_17799.x | (_17799.y << 8u)) | (_17799.z << 16u)) | (_17799.w << 24u));
                int _17750 = in.m_660 + 17;
                int2 _17831 = int2(_278.get_width(), _278.get_height());
                int _17832 = _17831.x;
                uint4 _17846 = uint4((_278.read(uint2(int2(spvSMod(_17750, _17832), _17750 / _17832)), 0) * 255.0) + float4(0.5));
                float _17805 = as_type<float>(((_17846.x | (_17846.y << 8u)) | (_17846.z << 16u)) | (_17846.w << 24u));
                bool _23591;
                do
                {
                    bool _17863 = any(_16786 < _17112.xy);
                    bool _17872;
                    if (!_17863)
                    {
                        _17872 = any(_16786 >= _17112.zw);
                    }
                    else
                    {
                        _17872 = _17863;
                    }
                    if (_17872)
                    {
                        _23591 = false;
                        break;
                    }
                    float2 _17880 = (_17112.zw - _17112.xy) * 0.5;
                    float2 _17886 = _16786 - (_17112.xy + _17880);
                    float _23590;
                    if (_17886.y < 0.0)
                    {
                        _23590 = (_17886.x < 0.0) ? _17654 : _17701;
                    }
                    else
                    {
                        _23590 = (_17886.x < 0.0) ? _17805 : _17758;
                    }
                    float2 _17924 = fast::max((abs(_17886) - _17880) + float2(_23590), float2(0.0));
                    _23591 = dot(_17924, _17924) <= (_23590 * _23590);
                    break;
                } while(false);
                if (!_23591)
                {
                    _23602 = false;
                    break;
                }
                if (_1567 != 2)
                {
                    _23602 = true;
                    break;
                }
                int _15304 = in.m_660 + 18;
                int2 _17965 = int2(_278.get_width(), _278.get_height());
                int _17966 = _17965.x;
                uint4 _17980 = uint4((_278.read(uint2(int2(spvSMod(_15304, _17966), _15304 / _17966)), 0) * 255.0) + float4(0.5));
                float _17939 = as_type<float>(((_17980.x | (_17980.y << 8u)) | (_17980.z << 16u)) | (_17980.w << 24u));
                float _15309 = -_17939;
                float4 _15313 = _17112 + float4(_17939, _17939, _15309, _15309);
                float4 _15319 = fast::max(float4(_17654, _17701, _17758, _17805) - float4(_17939), float4(0.0));
                bool _23595;
                do
                {
                    float2 _17995 = _15313.xy;
                    bool _17997 = any(_16786 < _17995);
                    bool _18006;
                    if (!_17997)
                    {
                        _18006 = any(_16786 >= _15313.zw);
                    }
                    else
                    {
                        _18006 = _17997;
                    }
                    if (_18006)
                    {
                        _23595 = false;
                        break;
                    }
                    float2 _18014 = (_15313.zw - _17995) * 0.5;
                    float2 _18020 = _16786 - (_17995 + _18014);
                    float _23594;
                    if (_18020.y < 0.0)
                    {
                        float _23593;
                        if (_18020.x < 0.0)
                        {
                            _23593 = _15319.x;
                        }
                        else
                        {
                            _23593 = _15319.y;
                        }
                        _23594 = _23593;
                    }
                    else
                    {
                        float _23592;
                        if (_18020.x < 0.0)
                        {
                            _23592 = _15319.w;
                        }
                        else
                        {
                            _23592 = _15319.z;
                        }
                        _23594 = _23592;
                    }
                    float2 _18058 = fast::max((abs(_18020) - _18014) + float2(_23594), float2(0.0));
                    _23595 = dot(_18058, _18058) <= (_23594 * _23594);
                    break;
                } while(false);
                _23602 = !_23595;
                break;
            } while(false);
            if (_23602)
            {
                _24065 = _23409 + 0.25;
            }
            else
            {
                _24065 = _23409;
            }
        }
        if (_23409 == 0.0)
        {
            discard_fragment();
        }
        int _2107 = in.m_660 + 2;
        int2 _18093 = int2(_278.get_width(), _278.get_height());
        int _18094 = _18093.x;
        uint4 _18108 = uint4((_278.read(uint2(int2(spvSMod(_2107, _18094), _2107 / _18094)), 0) * 255.0) + float4(0.5));
        int _2110 = int(((_18108.x | (_18108.y << 8u)) | (_18108.z << 16u)) | (_18108.w << 24u));
        float4 _23421;
        do
        {
            int2 _18310 = int2(_278.get_width(), _278.get_height());
            int _18311 = _18310.x;
            uint4 _18325 = uint4((_278.read(uint2(int2(spvSMod(_2110, _18311), _2110 / _18311)), 0) * 255.0) + float4(0.5));
            int _18140 = int(((_18325.x | (_18325.y << 8u)) | (_18325.z << 16u)) | (_18325.w << 24u));
            if (_18140 == 0)
            {
                int _18145 = _2110 + 1;
                int2 _18339 = int2(_278.get_width(), _278.get_height());
                int _18340 = _18339.x;
                _23421 = float4(uint4((_278.read(uint2(int2(spvSMod(_18145, _18340), _18145 / _18340)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _18150 = _2110 + 1;
            int2 _18396 = int2(_278.get_width(), _278.get_height());
            int _18397 = _18396.x;
            uint4 _18411 = uint4((_278.read(uint2(int2(spvSMod(_18150, _18397), _18150 / _18397)), 0) * 255.0) + float4(0.5));
            int _18362 = _2110 + 2;
            int2 _18443 = int2(_278.get_width(), _278.get_height());
            int _18444 = _18443.x;
            uint4 _18458 = uint4((_278.read(uint2(int2(spvSMod(_18362, _18444), _18362 / _18444)), 0) * 255.0) + float4(0.5));
            float2 _18152 = in.m_491 - float2(as_type<float>(((_18411.x | (_18411.y << 8u)) | (_18411.z << 16u)) | (_18411.w << 24u)), as_type<float>(((_18458.x | (_18458.y << 8u)) | (_18458.z << 16u)) | (_18458.w << 24u)));
            int _18154 = _2110 + 3;
            int2 _18500 = int2(_278.get_width(), _278.get_height());
            int _18501 = _18500.x;
            uint4 _18515 = uint4((_278.read(uint2(int2(spvSMod(_18154, _18501), _18154 / _18501)), 0) * 255.0) + float4(0.5));
            float _18474 = as_type<float>(((_18515.x | (_18515.y << 8u)) | (_18515.z << 16u)) | (_18515.w << 24u));
            int _18466 = _2110 + 4;
            int2 _18547 = int2(_278.get_width(), _278.get_height());
            int _18548 = _18547.x;
            uint4 _18562 = uint4((_278.read(uint2(int2(spvSMod(_18466, _18548), _18466 / _18548)), 0) * 255.0) + float4(0.5));
            float _23410;
            if (_18140 == 1)
            {
                _23410 = dot(_18152, float2(_18474, as_type<float>(((_18562.x | (_18562.y << 8u)) | (_18562.z << 16u)) | (_18562.w << 24u))));
            }
            else
            {
                float _23411;
                if (_18140 == 2)
                {
                    _23411 = length(_18152) * _18474;
                }
                else
                {
                    _23411 = fract(((precise::atan2(_18152.y, _18152.x) * 0.15915493667125701904296875) + 0.5) - _18474);
                }
                _23410 = _23411;
            }
            int _18186 = _2110 + 5;
            int2 _18588 = int2(_278.get_width(), _278.get_height());
            int _18589 = _18588.x;
            uint4 _18603 = uint4((_278.read(uint2(int2(spvSMod(_18186, _18589), _18186 / _18589)), 0) * 255.0) + float4(0.5));
            int _18188 = int(((_18603.x | (_18603.y << 8u)) | (_18603.z << 16u)) | (_18603.w << 24u));
            float _23412;
            if (_18188 == 1)
            {
                _23412 = fract(_23410);
            }
            else
            {
                _23412 = _23410;
            }
            float _23413;
            if (_18188 == 2)
            {
                _23413 = 1.0 - abs(mod(_23412, 2.0) - 1.0);
            }
            else
            {
                _23413 = _23412;
            }
            int _18205 = _2110 + 6;
            int2 _18629 = int2(_278.get_width(), _278.get_height());
            int _18630 = _18629.x;
            uint4 _18644 = uint4((_278.read(uint2(int2(spvSMod(_18205, _18630), _18205 / _18630)), 0) * 255.0) + float4(0.5));
            int _18207 = int(((_18644.x | (_18644.y << 8u)) | (_18644.z << 16u)) | (_18644.w << 24u));
            int _18209 = _2110 + 7;
            if (_18207 == 0)
            {
                _23421 = float4(0.0);
                break;
            }
            if ((_18207 == 1) || (_23413 <= 0.0))
            {
                int _18221 = _2110 + 8;
                int2 _18658 = int2(_278.get_width(), _278.get_height());
                int _18659 = _18658.x;
                _23421 = float4(uint4((_278.read(uint2(int2(spvSMod(_18221, _18659), _18221 / _18659)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_23413 >= 1.0)
            {
                int _18231 = (_18209 + (2 * _18207)) - 1;
                int2 _18687 = int2(_278.get_width(), _278.get_height());
                int _18688 = _18687.x;
                _23421 = float4(uint4((_278.read(uint2(int2(spvSMod(_18231, _18688), _18231 / _18688)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _23416;
            _23416 = _18209;
            int _23414 = 1;
            for (;;)
            {
                bool _18239 = _23414 < (_18207 - 1);
                bool _18247;
                if (_18239)
                {
                    int _18243 = _23416 + 2;
                    int2 _18734 = int2(_278.get_width(), _278.get_height());
                    int _18735 = _18734.x;
                    uint4 _18749 = uint4((_278.read(uint2(int2(spvSMod(_18243, _18735), _18243 / _18735)), 0) * 255.0) + float4(0.5));
                    _18247 = _23413 > as_type<float>(((_18749.x | (_18749.y << 8u)) | (_18749.z << 16u)) | (_18749.w << 24u));
                }
                else
                {
                    _18247 = _18239;
                }
                if (_18247)
                {
                    _23416 += 2;
                    _23414++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _18781 = int2(_278.get_width(), _278.get_height());
            int _18782 = _18781.x;
            uint4 _18796 = uint4((_278.read(uint2(int2(spvSMod(_23416, _18782), _23416 / _18782)), 0) * 255.0) + float4(0.5));
            float _18755 = as_type<float>(((_18796.x | (_18796.y << 8u)) | (_18796.z << 16u)) | (_18796.w << 24u));
            int _18258 = _23416 + 2;
            int2 _18828 = int2(_278.get_width(), _278.get_height());
            int _18829 = _18828.x;
            uint4 _18843 = uint4((_278.read(uint2(int2(spvSMod(_18258, _18829), _18258 / _18829)), 0) * 255.0) + float4(0.5));
            float _18802 = as_type<float>(((_18843.x | (_18843.y << 8u)) | (_18843.z << 16u)) | (_18843.w << 24u));
            int _18261 = _23416 + 1;
            int2 _18857 = int2(_278.get_width(), _278.get_height());
            int _18858 = _18857.x;
            int _18264 = _23416 + 3;
            int2 _18886 = int2(_278.get_width(), _278.get_height());
            int _18887 = _18886.x;
            float _23419;
            if (_18802 > _18755)
            {
                _23419 = fast::clamp((_23413 - _18755) / (_18802 - _18755), 0.0, 1.0);
            }
            else
            {
                _23419 = 0.0;
            }
            _23421 = mix(float4(uint4((_278.read(uint2(int2(spvSMod(_18261, _18858), _18261 / _18858)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_278.read(uint2(int2(spvSMod(_18264, _18887), _18264 / _18887)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_23419));
            break;
        } while(false);
        float4 _23543;
        if (_1894)
        {
            int2 _18957 = int2(_278.get_width(), _278.get_height());
            int _18958 = _18957.x;
            uint4 _18972 = uint4((_278.read(uint2(int2(spvSMod(_1662, _18958), _1662 / _18958)), 0) * 255.0) + float4(0.5));
            int _18923 = in.m_660 + 11;
            int2 _19004 = int2(_278.get_width(), _278.get_height());
            int _19005 = _19004.x;
            uint4 _19019 = uint4((_278.read(uint2(int2(spvSMod(_18923, _19005), _18923 / _19005)), 0) * 255.0) + float4(0.5));
            int _18909 = in.m_660 + 12;
            int2 _19061 = int2(_278.get_width(), _278.get_height());
            int _19062 = _19061.x;
            uint4 _19076 = uint4((_278.read(uint2(int2(spvSMod(_18909, _19062), _18909 / _19062)), 0) * 255.0) + float4(0.5));
            int _19027 = in.m_660 + 13;
            int2 _19108 = int2(_278.get_width(), _278.get_height());
            int _19109 = _19108.x;
            uint4 _19123 = uint4((_278.read(uint2(int2(spvSMod(_19027, _19109), _19027 / _19109)), 0) * 255.0) + float4(0.5));
            float4 _18915 = float4(as_type<float>(((_18972.x | (_18972.y << 8u)) | (_18972.z << 16u)) | (_18972.w << 24u)), as_type<float>(((_19019.x | (_19019.y << 8u)) | (_19019.z << 16u)) | (_19019.w << 24u)), as_type<float>(((_19076.x | (_19076.y << 8u)) | (_19076.z << 16u)) | (_19076.w << 24u)), as_type<float>(((_19123.x | (_19123.y << 8u)) | (_19123.z << 16u)) | (_19123.w << 24u)));
            int _2129 = in.m_660 + 14;
            int2 _19179 = int2(_278.get_width(), _278.get_height());
            int _19180 = _19179.x;
            uint4 _19194 = uint4((_278.read(uint2(int2(spvSMod(_2129, _19180), _2129 / _19180)), 0) * 255.0) + float4(0.5));
            int _19145 = in.m_660 + 15;
            int2 _19226 = int2(_278.get_width(), _278.get_height());
            int _19227 = _19226.x;
            uint4 _19241 = uint4((_278.read(uint2(int2(spvSMod(_19145, _19227), _19145 / _19227)), 0) * 255.0) + float4(0.5));
            int _19131 = in.m_660 + 16;
            int2 _19283 = int2(_278.get_width(), _278.get_height());
            int _19284 = _19283.x;
            uint4 _19298 = uint4((_278.read(uint2(int2(spvSMod(_19131, _19284), _19131 / _19284)), 0) * 255.0) + float4(0.5));
            int _19249 = in.m_660 + 17;
            int2 _19330 = int2(_278.get_width(), _278.get_height());
            int _19331 = _19330.x;
            uint4 _19345 = uint4((_278.read(uint2(int2(spvSMod(_19249, _19331), _19249 / _19331)), 0) * 255.0) + float4(0.5));
            float4 _19137 = float4(as_type<float>(((_19194.x | (_19194.y << 8u)) | (_19194.z << 16u)) | (_19194.w << 24u)), as_type<float>(((_19241.x | (_19241.y << 8u)) | (_19241.z << 16u)) | (_19241.w << 24u)), as_type<float>(((_19298.x | (_19298.y << 8u)) | (_19298.z << 16u)) | (_19298.w << 24u)), as_type<float>(((_19345.x | (_19345.y << 8u)) | (_19345.z << 16u)) | (_19345.w << 24u)));
            int _2134 = in.m_660 + 4;
            int2 _19408 = int2(_278.get_width(), _278.get_height());
            int _19409 = _19408.x;
            uint4 _19423 = uint4((_278.read(uint2(int2(spvSMod(_2134, _19409), _2134 / _19409)), 0) * 255.0) + float4(0.5));
            int _19374 = in.m_660 + 5;
            int2 _19455 = int2(_278.get_width(), _278.get_height());
            int _19456 = _19455.x;
            uint4 _19470 = uint4((_278.read(uint2(int2(spvSMod(_19374, _19456), _19374 / _19456)), 0) * 255.0) + float4(0.5));
            int _19357 = in.m_660 + 6;
            int2 _19512 = int2(_278.get_width(), _278.get_height());
            int _19513 = _19512.x;
            uint4 _19527 = uint4((_278.read(uint2(int2(spvSMod(_19357, _19513), _19357 / _19513)), 0) * 255.0) + float4(0.5));
            int _19478 = in.m_660 + 7;
            int2 _19559 = int2(_278.get_width(), _278.get_height());
            int _19560 = _19559.x;
            uint4 _19574 = uint4((_278.read(uint2(int2(spvSMod(_19478, _19560), _19478 / _19560)), 0) * 255.0) + float4(0.5));
            int _19364 = in.m_660 + 8;
            int2 _19616 = int2(_278.get_width(), _278.get_height());
            int _19617 = _19616.x;
            uint4 _19631 = uint4((_278.read(uint2(int2(spvSMod(_19364, _19617), _19364 / _19617)), 0) * 255.0) + float4(0.5));
            int _19582 = in.m_660 + 9;
            int2 _19663 = int2(_278.get_width(), _278.get_height());
            int _19664 = _19663.x;
            uint4 _19678 = uint4((_278.read(uint2(int2(spvSMod(_19582, _19664), _19582 / _19664)), 0) * 255.0) + float4(0.5));
            float2 _2143 = (((float2(as_type<float>(((_19423.x | (_19423.y << 8u)) | (_19423.z << 16u)) | (_19423.w << 24u)), as_type<float>(((_19470.x | (_19470.y << 8u)) | (_19470.z << 16u)) | (_19470.w << 24u))) * in.m_491.x) + (float2(as_type<float>(((_19527.x | (_19527.y << 8u)) | (_19527.z << 16u)) | (_19527.w << 24u)), as_type<float>(((_19574.x | (_19574.y << 8u)) | (_19574.z << 16u)) | (_19574.w << 24u))) * in.m_491.y)) + float2(as_type<float>(((_19631.x | (_19631.y << 8u)) | (_19631.z << 16u)) | (_19631.w << 24u)), as_type<float>(((_19678.x | (_19678.y << 8u)) | (_19678.z << 16u)) | (_19678.w << 24u)))) - _18915.xy;
            float2 _2148 = _18915.zw - _18915.xy;
            float4 _23484;
            if (_1893)
            {
                float4 _23483;
                do
                {
                    float2 _19725 = fast::max(_2148, float2(9.9999997473787516355514526367188e-05));
                    int _19733 = in.m_660 + 39;
                    int2 _19966 = int2(_278.get_width(), _278.get_height());
                    int _19967 = _19966.x;
                    uint4 _19981 = uint4((_278.read(uint2(int2(spvSMod(_19733, _19967), _19733 / _19967)), 0) * 255.0) + float4(0.5));
                    int _19932 = in.m_660 + 40;
                    int2 _20013 = int2(_278.get_width(), _278.get_height());
                    int _20014 = _20013.x;
                    uint4 _20028 = uint4((_278.read(uint2(int2(spvSMod(_19932, _20014), _19932 / _20014)), 0) * 255.0) + float4(0.5));
                    float2 _19740 = (_2143 / _19725) - (float2(as_type<float>(((_19981.x | (_19981.y << 8u)) | (_19981.z << 16u)) | (_19981.w << 24u)), as_type<float>(((_20028.x | (_20028.y << 8u)) | (_20028.z << 16u)) | (_20028.w << 24u))) / fast::max(_19725, float2(1.0)));
                    bool _19743 = any(_19740 < float2(0.0));
                    bool _19750;
                    if (!_19743)
                    {
                        _19750 = any(_19740 > float2(1.0));
                    }
                    else
                    {
                        _19750 = _19743;
                    }
                    if (_19750)
                    {
                        _23483 = float4(0.0);
                        break;
                    }
                    float4 _19760 = _1159.sample(_1159Smplr, mix(_19137.xy, _19137.zw, _19740));
                    int _19762 = in.m_660 + 18;
                    int2 _20054 = int2(_278.get_width(), _278.get_height());
                    int _20055 = _20054.x;
                    uint4 _20069 = uint4((_278.read(uint2(int2(spvSMod(_19762, _20055), _19762 / _20055)), 0) * 255.0) + float4(0.5));
                    if (int(((_20069.x | (_20069.y << 8u)) | (_20069.z << 16u)) | (_20069.w << 24u)) == 0)
                    {
                        _23483 = _19760;
                        break;
                    }
                    float _19770 = _19760.w;
                    float3 _23482;
                    if (_19770 > 9.9999997473787516355514526367188e-05)
                    {
                        _23482 = _19760.xyz / float3(_19770);
                    }
                    else
                    {
                        _23482 = float3(0.0);
                    }
                    int _19783 = in.m_660 + 19;
                    int2 _20101 = int2(_278.get_width(), _278.get_height());
                    int _20102 = _20101.x;
                    uint4 _20116 = uint4((_278.read(uint2(int2(spvSMod(_19783, _20102), _19783 / _20102)), 0) * 255.0) + float4(0.5));
                    int _19791 = in.m_660 + 20;
                    int2 _20148 = int2(_278.get_width(), _278.get_height());
                    int _20149 = _20148.x;
                    uint4 _20163 = uint4((_278.read(uint2(int2(spvSMod(_19791, _20149), _19791 / _20149)), 0) * 255.0) + float4(0.5));
                    int _19798 = in.m_660 + 21;
                    int2 _20195 = int2(_278.get_width(), _278.get_height());
                    int _20196 = _20195.x;
                    uint4 _20210 = uint4((_278.read(uint2(int2(spvSMod(_19798, _20196), _19798 / _20196)), 0) * 255.0) + float4(0.5));
                    int _19805 = in.m_660 + 22;
                    int2 _20242 = int2(_278.get_width(), _278.get_height());
                    int _20243 = _20242.x;
                    uint4 _20257 = uint4((_278.read(uint2(int2(spvSMod(_19805, _20243), _19805 / _20243)), 0) * 255.0) + float4(0.5));
                    int _19811 = in.m_660 + 23;
                    int2 _20289 = int2(_278.get_width(), _278.get_height());
                    int _20290 = _20289.x;
                    uint4 _20304 = uint4((_278.read(uint2(int2(spvSMod(_19811, _20290), _19811 / _20290)), 0) * 255.0) + float4(0.5));
                    int _19815 = in.m_660 + 24;
                    int2 _20336 = int2(_278.get_width(), _278.get_height());
                    int _20337 = _20336.x;
                    uint4 _20351 = uint4((_278.read(uint2(int2(spvSMod(_19815, _20337), _19815 / _20337)), 0) * 255.0) + float4(0.5));
                    int _19821 = in.m_660 + 25;
                    int2 _20383 = int2(_278.get_width(), _278.get_height());
                    int _20384 = _20383.x;
                    uint4 _20398 = uint4((_278.read(uint2(int2(spvSMod(_19821, _20384), _19821 / _20384)), 0) * 255.0) + float4(0.5));
                    int _19828 = in.m_660 + 26;
                    int2 _20430 = int2(_278.get_width(), _278.get_height());
                    int _20431 = _20430.x;
                    uint4 _20445 = uint4((_278.read(uint2(int2(spvSMod(_19828, _20431), _19828 / _20431)), 0) * 255.0) + float4(0.5));
                    int _19835 = in.m_660 + 27;
                    int2 _20477 = int2(_278.get_width(), _278.get_height());
                    int _20478 = _20477.x;
                    uint4 _20492 = uint4((_278.read(uint2(int2(spvSMod(_19835, _20478), _19835 / _20478)), 0) * 255.0) + float4(0.5));
                    int _19841 = in.m_660 + 28;
                    int2 _20524 = int2(_278.get_width(), _278.get_height());
                    int _20525 = _20524.x;
                    uint4 _20539 = uint4((_278.read(uint2(int2(spvSMod(_19841, _20525), _19841 / _20525)), 0) * 255.0) + float4(0.5));
                    int _19845 = in.m_660 + 29;
                    int2 _20571 = int2(_278.get_width(), _278.get_height());
                    int _20572 = _20571.x;
                    uint4 _20586 = uint4((_278.read(uint2(int2(spvSMod(_19845, _20572), _19845 / _20572)), 0) * 255.0) + float4(0.5));
                    int _19851 = in.m_660 + 30;
                    int2 _20618 = int2(_278.get_width(), _278.get_height());
                    int _20619 = _20618.x;
                    uint4 _20633 = uint4((_278.read(uint2(int2(spvSMod(_19851, _20619), _19851 / _20619)), 0) * 255.0) + float4(0.5));
                    int _19858 = in.m_660 + 31;
                    int2 _20665 = int2(_278.get_width(), _278.get_height());
                    int _20666 = _20665.x;
                    uint4 _20680 = uint4((_278.read(uint2(int2(spvSMod(_19858, _20666), _19858 / _20666)), 0) * 255.0) + float4(0.5));
                    int _19865 = in.m_660 + 32;
                    int2 _20712 = int2(_278.get_width(), _278.get_height());
                    int _20713 = _20712.x;
                    uint4 _20727 = uint4((_278.read(uint2(int2(spvSMod(_19865, _20713), _19865 / _20713)), 0) * 255.0) + float4(0.5));
                    int _19871 = in.m_660 + 33;
                    int2 _20759 = int2(_278.get_width(), _278.get_height());
                    int _20760 = _20759.x;
                    uint4 _20774 = uint4((_278.read(uint2(int2(spvSMod(_19871, _20760), _19871 / _20760)), 0) * 255.0) + float4(0.5));
                    int _19875 = in.m_660 + 34;
                    int2 _20806 = int2(_278.get_width(), _278.get_height());
                    int _20807 = _20806.x;
                    uint4 _20821 = uint4((_278.read(uint2(int2(spvSMod(_19875, _20807), _19875 / _20807)), 0) * 255.0) + float4(0.5));
                    int _19881 = in.m_660 + 35;
                    int2 _20853 = int2(_278.get_width(), _278.get_height());
                    int _20854 = _20853.x;
                    uint4 _20868 = uint4((_278.read(uint2(int2(spvSMod(_19881, _20854), _19881 / _20854)), 0) * 255.0) + float4(0.5));
                    int _19888 = in.m_660 + 36;
                    int2 _20900 = int2(_278.get_width(), _278.get_height());
                    int _20901 = _20900.x;
                    uint4 _20915 = uint4((_278.read(uint2(int2(spvSMod(_19888, _20901), _19888 / _20901)), 0) * 255.0) + float4(0.5));
                    int _19895 = in.m_660 + 37;
                    int2 _20947 = int2(_278.get_width(), _278.get_height());
                    int _20948 = _20947.x;
                    uint4 _20962 = uint4((_278.read(uint2(int2(spvSMod(_19895, _20948), _19895 / _20948)), 0) * 255.0) + float4(0.5));
                    int _19901 = in.m_660 + 38;
                    int2 _20994 = int2(_278.get_width(), _278.get_height());
                    int _20995 = _20994.x;
                    uint4 _21009 = uint4((_278.read(uint2(int2(spvSMod(_19901, _20995), _19901 / _20995)), 0) * 255.0) + float4(0.5));
                    float4 _19908 = float4(((((as_type<float>(((_20116.x | (_20116.y << 8u)) | (_20116.z << 16u)) | (_20116.w << 24u)) * _23482.x) + (as_type<float>(((_20163.x | (_20163.y << 8u)) | (_20163.z << 16u)) | (_20163.w << 24u)) * _23482.y)) + (as_type<float>(((_20210.x | (_20210.y << 8u)) | (_20210.z << 16u)) | (_20210.w << 24u)) * _23482.z)) + (as_type<float>(((_20257.x | (_20257.y << 8u)) | (_20257.z << 16u)) | (_20257.w << 24u)) * _19770)) + as_type<float>(((_20304.x | (_20304.y << 8u)) | (_20304.z << 16u)) | (_20304.w << 24u)), ((((as_type<float>(((_20351.x | (_20351.y << 8u)) | (_20351.z << 16u)) | (_20351.w << 24u)) * _23482.x) + (as_type<float>(((_20398.x | (_20398.y << 8u)) | (_20398.z << 16u)) | (_20398.w << 24u)) * _23482.y)) + (as_type<float>(((_20445.x | (_20445.y << 8u)) | (_20445.z << 16u)) | (_20445.w << 24u)) * _23482.z)) + (as_type<float>(((_20492.x | (_20492.y << 8u)) | (_20492.z << 16u)) | (_20492.w << 24u)) * _19770)) + as_type<float>(((_20539.x | (_20539.y << 8u)) | (_20539.z << 16u)) | (_20539.w << 24u)), ((((as_type<float>(((_20586.x | (_20586.y << 8u)) | (_20586.z << 16u)) | (_20586.w << 24u)) * _23482.x) + (as_type<float>(((_20633.x | (_20633.y << 8u)) | (_20633.z << 16u)) | (_20633.w << 24u)) * _23482.y)) + (as_type<float>(((_20680.x | (_20680.y << 8u)) | (_20680.z << 16u)) | (_20680.w << 24u)) * _23482.z)) + (as_type<float>(((_20727.x | (_20727.y << 8u)) | (_20727.z << 16u)) | (_20727.w << 24u)) * _19770)) + as_type<float>(((_20774.x | (_20774.y << 8u)) | (_20774.z << 16u)) | (_20774.w << 24u)), ((((as_type<float>(((_20821.x | (_20821.y << 8u)) | (_20821.z << 16u)) | (_20821.w << 24u)) * _23482.x) + (as_type<float>(((_20868.x | (_20868.y << 8u)) | (_20868.z << 16u)) | (_20868.w << 24u)) * _23482.y)) + (as_type<float>(((_20915.x | (_20915.y << 8u)) | (_20915.z << 16u)) | (_20915.w << 24u)) * _23482.z)) + (as_type<float>(((_20962.x | (_20962.y << 8u)) | (_20962.z << 16u)) | (_20962.w << 24u)) * _19770)) + as_type<float>(((_21009.x | (_21009.y << 8u)) | (_21009.z << 16u)) | (_21009.w << 24u)));
                    float4 _19911 = fast::clamp(_19908, float4(0.0), float4(1.0));
                    float _19915 = _19911.w;
                    _23483 = float4(_19911.xyz * _19915, _19915);
                    break;
                } while(false);
                _23484 = _23483;
            }
            else
            {
                float2 _2171 = mix(_19137.xy, _19137.zw, _2143 / _2148);
                float4 _21043 = _1159.sample(_1159Smplr, _2171);
                float _21044 = _21043.x;
                float4 _21047 = _1378.sample(_1378Smplr, _2171);
                float _21051 = _21047.x - 0.5;
                float _21054 = _21047.y - 0.5;
                int _21056 = in.m_660 + 18;
                int2 _21221 = int2(_278.get_width(), _278.get_height());
                int _21222 = _21221.x;
                uint4 _21236 = uint4((_278.read(uint2(int2(spvSMod(_21056, _21222), _21056 / _21222)), 0) * 255.0) + float4(0.5));
                float _23422;
                float _23423;
                float _23424;
                if (as_type<float>(((_21236.x | (_21236.y << 8u)) | (_21236.z << 16u)) | (_21236.w << 24u)) > 0.5)
                {
                    _23424 = _21051 * 1.13839280605316162109375;
                    _23423 = _21054 * 1.13839280605316162109375;
                    _23422 = (_21044 - 0.062745101749897003173828125) * 1.16438353061676025390625;
                }
                else
                {
                    _23424 = _21051;
                    _23423 = _21054;
                    _23422 = _21044;
                }
                int _21069 = in.m_660 + 19;
                int2 _21268 = int2(_278.get_width(), _278.get_height());
                int _21269 = _21268.x;
                uint4 _21283 = uint4((_278.read(uint2(int2(spvSMod(_21069, _21269), _21069 / _21269)), 0) * 255.0) + float4(0.5));
                float _21242 = as_type<float>(((_21283.x | (_21283.y << 8u)) | (_21283.z << 16u)) | (_21283.w << 24u));
                int _21072 = in.m_660 + 20;
                int2 _21315 = int2(_278.get_width(), _278.get_height());
                int _21316 = _21315.x;
                uint4 _21330 = uint4((_278.read(uint2(int2(spvSMod(_21072, _21316), _21072 / _21316)), 0) * 255.0) + float4(0.5));
                float _21289 = as_type<float>(((_21330.x | (_21330.y << 8u)) | (_21330.z << 16u)) | (_21330.w << 24u));
                float _21075 = 1.0 - _21242;
                float _21077 = _21075 - _21289;
                float _21084 = _23422 + ((2.0 * _21075) * _23423);
                float _21089 = 1.0 - _21289;
                float _21105 = (_23422 - ((((2.0 * _21289) * _21089) / _21077) * _23424)) - ((((2.0 * _21242) * _21075) / _21077) * _23423);
                float _21112 = _23422 + ((2.0 * _21089) * _23424);
                int _21114 = in.m_660 + 21;
                int2 _21362 = int2(_278.get_width(), _278.get_height());
                int _21363 = _21362.x;
                uint4 _21377 = uint4((_278.read(uint2(int2(spvSMod(_21114, _21363), _21114 / _21363)), 0) * 255.0) + float4(0.5));
                float _21336 = as_type<float>(((_21377.x | (_21377.y << 8u)) | (_21377.z << 16u)) | (_21377.w << 24u));
                float _23455;
                float _23469;
                float _23478;
                if ((_21336 > 1.5) && (_21336 < 2.5))
                {
                    float _21395 = powr(fast::clamp(_21084, 0.0, 1.0), 0.0126833133399486541748046875);
                    float _21411 = powr(fast::max(_21395 - 0.8359375, 0.0) / fast::max(18.8515625 - (18.6875 * _21395), 9.9999999747524270787835121154785e-07), 6.277394771575927734375) * 0.100000001490116119384765625;
                    float _21425 = fast::clamp(_21411 / (1.0 + _21411), 0.0, 1.0);
                    float _23449;
                    if (_21425 <= 0.003130800090730190277099609375)
                    {
                        _23449 = _21425 * 12.9200000762939453125;
                    }
                    else
                    {
                        _23449 = (1.05499994754791259765625 * powr(_21425, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                    }
                    float _21455 = powr(fast::clamp(_21105, 0.0, 1.0), 0.0126833133399486541748046875);
                    float _21471 = powr(fast::max(_21455 - 0.8359375, 0.0) / fast::max(18.8515625 - (18.6875 * _21455), 9.9999999747524270787835121154785e-07), 6.277394771575927734375) * 0.100000001490116119384765625;
                    float _21485 = fast::clamp(_21471 / (1.0 + _21471), 0.0, 1.0);
                    float _23451;
                    if (_21485 <= 0.003130800090730190277099609375)
                    {
                        _23451 = _21485 * 12.9200000762939453125;
                    }
                    else
                    {
                        _23451 = (1.05499994754791259765625 * powr(_21485, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                    }
                    float _21515 = powr(fast::clamp(_21112, 0.0, 1.0), 0.0126833133399486541748046875);
                    float _21531 = powr(fast::max(_21515 - 0.8359375, 0.0) / fast::max(18.8515625 - (18.6875 * _21515), 9.9999999747524270787835121154785e-07), 6.277394771575927734375) * 0.100000001490116119384765625;
                    float _21545 = fast::clamp(_21531 / (1.0 + _21531), 0.0, 1.0);
                    float _23454;
                    if (_21545 <= 0.003130800090730190277099609375)
                    {
                        _23454 = _21545 * 12.9200000762939453125;
                    }
                    else
                    {
                        _23454 = (1.05499994754791259765625 * powr(_21545, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                    }
                    _23478 = _23454;
                    _23469 = _23451;
                    _23455 = _23449;
                }
                else
                {
                    float _23458;
                    float _23471;
                    float _23479;
                    if (_21336 > 2.5)
                    {
                        float _21569 = fast::clamp(_21084, 0.0, 1.0);
                        float _23437;
                        if (_21569 <= 0.5)
                        {
                            _23437 = (_21569 * _21569) * 0.3333333432674407958984375;
                        }
                        else
                        {
                            _23437 = (exp((_21569 - 0.559910714626312255859375) * 5.591816425323486328125) + 0.28466892242431640625) * 0.083333335816860198974609375;
                        }
                        float _21590 = _23437 * 2.0;
                        float _21604 = fast::clamp(_21590 / (1.0 + _21590), 0.0, 1.0);
                        float _23438;
                        if (_21604 <= 0.003130800090730190277099609375)
                        {
                            _23438 = _21604 * 12.9200000762939453125;
                        }
                        else
                        {
                            _23438 = (1.05499994754791259765625 * powr(_21604, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                        }
                        float _21628 = fast::clamp(_21105, 0.0, 1.0);
                        float _23441;
                        if (_21628 <= 0.5)
                        {
                            _23441 = (_21628 * _21628) * 0.3333333432674407958984375;
                        }
                        else
                        {
                            _23441 = (exp((_21628 - 0.559910714626312255859375) * 5.591816425323486328125) + 0.28466892242431640625) * 0.083333335816860198974609375;
                        }
                        float _21649 = _23441 * 2.0;
                        float _21663 = fast::clamp(_21649 / (1.0 + _21649), 0.0, 1.0);
                        float _23442;
                        if (_21663 <= 0.003130800090730190277099609375)
                        {
                            _23442 = _21663 * 12.9200000762939453125;
                        }
                        else
                        {
                            _23442 = (1.05499994754791259765625 * powr(_21663, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                        }
                        float _21687 = fast::clamp(_21112, 0.0, 1.0);
                        float _23447;
                        if (_21687 <= 0.5)
                        {
                            _23447 = (_21687 * _21687) * 0.3333333432674407958984375;
                        }
                        else
                        {
                            _23447 = (exp((_21687 - 0.559910714626312255859375) * 5.591816425323486328125) + 0.28466892242431640625) * 0.083333335816860198974609375;
                        }
                        float _21708 = _23447 * 2.0;
                        float _21722 = fast::clamp(_21708 / (1.0 + _21708), 0.0, 1.0);
                        float _23448;
                        if (_21722 <= 0.003130800090730190277099609375)
                        {
                            _23448 = _21722 * 12.9200000762939453125;
                        }
                        else
                        {
                            _23448 = (1.05499994754791259765625 * powr(_21722, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                        }
                        _23479 = _23448;
                        _23471 = _23442;
                        _23458 = _23438;
                    }
                    else
                    {
                        float _23463;
                        float _23474;
                        float _23480;
                        if (_21336 > 0.5)
                        {
                            float _21740 = fast::clamp(_21084, 0.0, 1.0);
                            float _23431;
                            if (_21740 <= 0.003130800090730190277099609375)
                            {
                                _23431 = _21740 * 12.9200000762939453125;
                            }
                            else
                            {
                                _23431 = (1.05499994754791259765625 * powr(_21740, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                            }
                            float _21758 = fast::clamp(_21105, 0.0, 1.0);
                            float _23433;
                            if (_21758 <= 0.003130800090730190277099609375)
                            {
                                _23433 = _21758 * 12.9200000762939453125;
                            }
                            else
                            {
                                _23433 = (1.05499994754791259765625 * powr(_21758, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                            }
                            float _21776 = fast::clamp(_21112, 0.0, 1.0);
                            float _23436;
                            if (_21776 <= 0.003130800090730190277099609375)
                            {
                                _23436 = _21776 * 12.9200000762939453125;
                            }
                            else
                            {
                                _23436 = (1.05499994754791259765625 * powr(_21776, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                            }
                            _23480 = _23436;
                            _23474 = _23433;
                            _23463 = _23431;
                        }
                        else
                        {
                            bool _21152 = abs(_21242 - 0.2626999914646148681640625) < 0.001000000047497451305389404296875;
                            bool _21159;
                            if (_21152)
                            {
                                _21159 = abs(_21289 - 0.0593000017106533050537109375) < 0.001000000047497451305389404296875;
                            }
                            else
                            {
                                _21159 = _21152;
                            }
                            float _23466;
                            float _23476;
                            float _23481;
                            if (_21159)
                            {
                                float3 _21795 = fast::clamp(float3(_21084, _21105, _21112), float3(0.0), float3(1.0));
                                float _21797 = _21795.x;
                                float _21800 = _21795.y;
                                float _21804 = _21795.z;
                                float _21835 = fast::clamp(((1.660500049591064453125 * _21797) - (0.5875999927520751953125 * _21800)) - (0.072800002992153167724609375 * _21804), 0.0, 1.0);
                                float _23428;
                                if (_21835 <= 0.003130800090730190277099609375)
                                {
                                    _23428 = _21835 * 12.9200000762939453125;
                                }
                                else
                                {
                                    _23428 = (1.05499994754791259765625 * powr(_21835, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                                }
                                float _21853 = fast::clamp((((-0.124600000679492950439453125) * _21797) + (1.1328999996185302734375 * _21800)) - (0.008299999870359897613525390625 * _21804), 0.0, 1.0);
                                float _23429;
                                if (_21853 <= 0.003130800090730190277099609375)
                                {
                                    _23429 = _21853 * 12.9200000762939453125;
                                }
                                else
                                {
                                    _23429 = (1.05499994754791259765625 * powr(_21853, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                                }
                                float _21871 = fast::clamp((((-0.01820000074803829193115234375) * _21797) - (0.100599996745586395263671875 * _21800)) + (1.1187000274658203125 * _21804), 0.0, 1.0);
                                float _23430;
                                if (_21871 <= 0.003130800090730190277099609375)
                                {
                                    _23430 = _21871 * 12.9200000762939453125;
                                }
                                else
                                {
                                    _23430 = (1.05499994754791259765625 * powr(_21871, 0.4166666567325592041015625)) - 0.054999999701976776123046875;
                                }
                                _23481 = _23430;
                                _23476 = _23429;
                                _23466 = _23428;
                            }
                            else
                            {
                                _23481 = _21112;
                                _23476 = _21105;
                                _23466 = _21084;
                            }
                            _23480 = _23481;
                            _23474 = _23476;
                            _23463 = _23466;
                        }
                        _23479 = _23480;
                        _23471 = _23474;
                        _23458 = _23463;
                    }
                    _23478 = _23479;
                    _23469 = _23471;
                    _23455 = _23458;
                }
                _23484 = float4(fast::clamp(float3(_23455, _23469, _23478), float3(0.0), float3(1.0)), 1.0);
            }
            float4 _23544;
            if (_1888)
            {
                _23544 = _23421 * _23484;
            }
            else
            {
                if (!_1890)
                {
                    int _2198 = in.m_660 + 3;
                    int2 _21915 = int2(_278.get_width(), _278.get_height());
                    int _21916 = _21915.x;
                    uint4 _21930 = uint4((_278.read(uint2(int2(spvSMod(_2198, _21916), _2198 / _21916)), 0) * 255.0) + float4(0.5));
                    float _2202 = as_type<float>(((_21930.x | (_21930.y << 8u)) | (_21930.z << 16u)) | (_21930.w << 24u)) * _23409;
                    out.m_1656 = float4((_23421.xyz * _23484.xyz) * _2202, (_23421.w * _23484.w) * _2202);
                    break;
                }
                float4 _23396 = _23421;
                _23396.w = _23421.w * _23484.w;
                _23544 = _23396;
            }
            _23543 = _23544;
        }
        else
        {
            _23543 = _23421;
        }
        int _2227 = in.m_660 + 3;
        int2 _21962 = int2(_278.get_width(), _278.get_height());
        int _21963 = _21962.x;
        uint4 _21977 = uint4((_278.read(uint2(int2(spvSMod(_2227, _21963), _2227 / _21963)), 0) * 255.0) + float4(0.5));
        out.m_1656 = float4(_23543.xyz, (_23543.w * as_type<float>(((_21977.x | (_21977.y << 8u)) | (_21977.z << 16u)) | (_21977.w << 24u))) * _23409);
        break;
    } while(false);
    return out;
}

