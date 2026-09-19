#version 150

layout(std140) uniform u_resolution
{
    vec2 resolution;
};

layout(std140) uniform u_radius
{
    float radius;
};

uniform sampler2D u_texture;

out vec4 fragColor;


const int SAMPLES = 10;


float gaussian(float x,float sigma)
{
    return exp(
        -(x*x)/
        (2.0*sigma*sigma)
    );
}


void main()
{

    vec2 uv =
    gl_FragCoord.xy /
    resolution;


    vec4 color =
    vec4(0.0);


    float weightSum = 0.0;


    float sigma =
    float(SAMPLES)*0.5;



    // horizontal

    vec2 stepX =
    vec2(
    max(radius,1.0),
    0.0
    )
    /
    resolution;



    // vertical small component

    vec2 stepY =
    vec2(
    0.0,
    max(radius,1.0)*0.1
    )
    /
    resolution;



    for(int i=-SAMPLES;i<=SAMPLES;i++)
    {

        float w =
        gaussian(
            float(i),
            sigma
        );


        vec2 offset =
        stepX*
        float(i);


        color +=
        texture(
            u_texture,
            uv+offset
        )
        *
        w;


        color +=
        texture(
            u_texture,
            uv+stepY*float(i)
        )
        *
        w*
        0.35;



        weightSum +=
        w*1.35;

    }


    fragColor =
    color/
    weightSum;

}