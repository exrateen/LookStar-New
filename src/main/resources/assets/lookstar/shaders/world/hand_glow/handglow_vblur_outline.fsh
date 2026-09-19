#version 150

layout(std140) uniform u_resolution
{
    vec2 resolution;
};

layout(std140) uniform u_radius
{
    float radius;
};

layout(std140) uniform u_glowColor
{
    vec3 glowColor;
};

layout(std140) uniform u_intensity
{
    float intensity;
};

layout(std140) uniform u_flame
{
    vec4 flame;
};


uniform sampler2D u_texture;
uniform sampler2D u_original;


out vec4 fragColor;



/////////////////////////////////////////////////////

float hash(vec2 p)
{
    p = fract(p * vec2(234.34,456.54));
    p += dot(p,p+45.32);
    return fract(p.x*p.y);
}


float noise(vec2 p)
{
    vec2 i=floor(p);
    vec2 f=fract(p);

    f=f*f*(3.0-2.0*f);


    float a=hash(i);
    float b=hash(i+vec2(1,0));
    float c=hash(i+vec2(0,1));
    float d=hash(i+vec2(1,1));


    return mix(
        mix(a,b,f.x),
        mix(c,d,f.x),
        f.y
    );
}



float fbm(vec2 p)
{
    float v=0.0;
    float a=0.5;


    for(int i=0;i<6;i++)
    {
        v += noise(p)*a;

        p*=2.02;
        a*=0.5;
    }


    return v;
}





/////////////////////////////////////////////////////


void main()
{

    vec2 uv =
    gl_FragCoord.xy /
    resolution;



    float time =
    flame.x *
    max(flame.z,0.05);


    float power =
    max(flame.y,0.0);



    /////////////////////////////////////////////////////
    // smoke expansion
    /////////////////////////////////////////////////////


    float expand =
    0.002 +
    sin(time*2.0)*0.001;


    uv +=
    (uv-0.5)
    *
    expand;



    /////////////////////////////////////////////////////
    // distortion flow
    /////////////////////////////////////////////////////


    vec2 flow;


    flow.x =
    fbm(
        uv*4.0+
        vec2(
        time*0.18,
        time*0.07
        )
    );


    flow.y =
    fbm(
        uv*4.0+
        vec2(
        -time*0.11,
        time*0.23
        )
    );


    flow-=0.5;


    uv +=
    flow*
    0.01*
    power;




    /////////////////////////////////////////////////////
    // multi direction smoke blur
    /////////////////////////////////////////////////////


    vec2 dirs[4]=vec2[](
    vec2(1,0),
    vec2(-1,0),
    vec2(0,1),
    vec2(0,-1)
    );


    vec4 blurred =
    vec4(0.0);



    for(int d=0;d<4;d++)
    {
        for(int i=1;i<=3;i++)
        {

            blurred +=
            texture(
                u_texture,
                uv+
                dirs[d]
                *
                float(i)
                *
                radius
                /
                resolution
            );

        }
    }


    blurred/=24.0;



    /////////////////////////////////////////////////////
    // remove original sword
    /////////////////////////////////////////////////////


    float original =
    texture(
        u_original,
        uv
    ).a;


    float alpha =
    max(
        blurred.a-original,
        0.0
    );



    /////////////////////////////////////////////////////
    // smoke noise breakup
    /////////////////////////////////////////////////////


    float smoke =
    fbm(
        uv*22.0+
        vec2(
        time*0.12,
        -time*0.3
        )
    );


    float smoke2 =
    fbm(
        uv*40.0+
        vec2(
        -time*0.2,
        time*0.15
        )
    );



    float fog =
    smoothstep(
        0.15,
        0.85,
        smoke*0.6+
        smoke2*0.4
    );



    alpha *= mix(
        0.45,
        1.35,
        fog
    );




    /////////////////////////////////////////////////////
    // radial volumetric falloff
    /////////////////////////////////////////////////////


    float dist =
    length(
        uv-0.5
    );


    float fogFalloff =
    smoothstep(
        0.85,
        0.15,
        dist
    );


    alpha *= fogFalloff;



    /////////////////////////////////////////////////////
    // vertical fade
    /////////////////////////////////////////////////////


    float topFade =
    pow(
        1.0-uv.y,
        0.8
    );


    alpha*=topFade;



    /////////////////////////////////////////////////////
    // opacity
    /////////////////////////////////////////////////////


    alpha =
    clamp(
        alpha * 3.0,
        0.0,
        1.0
    );



    /////////////////////////////////////////////////////
    // color
    /////////////////////////////////////////////////////


    vec3 color = glowColor;

    fragColor =
    vec4(
    color*
    alpha*
    intensity,

    alpha*
    intensity
    );

}
