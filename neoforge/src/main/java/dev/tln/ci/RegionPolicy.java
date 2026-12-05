package dev.tln.ci;

/** Exact radial boundaries from rc38 startup_scripts/00_tln_region_rules.js. */
public final class RegionPolicy {
    private static final int[] LIMITS={900,1800,3000,4100,5000};
    private RegionPolicy(){}
    public static int region(double x,double z){
        if(!Double.isFinite(x)||!Double.isFinite(z))return -1;
        double d=x*x+z*z;
        for(int i=0;i<LIMITS.length;i++){double edge=(double)LIMITS[i]*LIMITS[i];if(d<edge||(i==4&&d==edge))return i+1;}
        return -1;
    }
    public static int equipmentTier(double x,double z){int r=region(x,z);return r<0?1:r;}
}
