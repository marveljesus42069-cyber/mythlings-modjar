package net.eatzacookie.overdrive;
public class ExtraTest {
    static int f=0;
    static void ok(boolean c,String m){ if(!c){f++;System.out.println("FAIL: "+m);} }
    public static void main(String[] a){
        for (String n : Presets.PROFILES) { Profile p = Presets.profile(n); ok(p.name.equals(n), n+" name"); }
        Profile pr = Presets.profile("Precision Aiming");
        ok(pr.layouts.get("Default", Action.FINE_AIM).in == Codes.R3, "precision fine aim R3");
        ok(pr.layouts.get("Default", Action.PLAYER_LIST).mod == Codes.LB, "precision player list combo");
        ok(Presets.profile("Building").layouts.mode == Profile.LayoutMode.BASE && Presets.profile("Building").layouts.base.equals("Building"), "building pinned");
        ok(Presets.profile("Building").isToggle(Action.SNEAK), "building toggle sneak");
        ok(!Presets.vib("Off").enabled && !Presets.vib("Combat only").get(Events.Haptic.MINING).on, "vib presets");
        Profile.Radial r = new Profile.Radial();
        ok(Handler.sectorAt(0,-1,r)==0, "up = slot 0");
        ok(Handler.sectorAt(1,0,r)==2, "right ~ slot 2 (90deg/40deg)");
        r.reverse = true; ok(Handler.sectorAt(1,0,r)==7, "reverse");
        r.reverse=false; r.rotate=40; ok(Handler.sectorAt(0,-1,r)==8, "rotate shifts");
        // adaptive blocks
        Profile.TFx w = new Profile.TFx(Profile.EffectMode.WEAPON,3,5,5,4);
        byte[] b = Triggers.block(w,1f);
        ok(b[0]==0x25 && (b[1]&0xff)==((1<<3)|(1<<5)) && b[3]==4, "weapon block");
        b = Triggers.block(new Profile.TFx(Profile.EffectMode.FEEDBACK,2,9,4,4),1f);
        ok(b[0]==0x21 && (((b[1]&0xff)|((b[2]&0xff)<<8))==0x3FC), "feedback zones 2..9");
        b = Triggers.block(new Profile.TFx(Profile.EffectMode.BOW,2,7,5,3),1f);
        ok(b[0]==0x22 && b[3]==(4|(2<<3)), "bow force pair");
        Profile.TFx off = new Profile.TFx(Profile.EffectMode.FEEDBACK,2,9,4,4); off.on=false;
        ok(Triggers.block(off,1f)[0]==0x05, "disabled = off");
        ok(Triggers.block(new Profile.TFx(Profile.EffectMode.FEEDBACK,2,9,4,4),0f)[0]==0x05, "master 0 = off");
        ok(Glyph.name(Codes.A, Profile.Glyphs.PLAYSTATION, Glyph.Family.XBOX).equals("Cross"), "ps glyph");
        ok(Glyph.name(Codes.A, Profile.Glyphs.AUTO, Glyph.Family.NINTENDO).equals("B"), "nintendo A->B");
        ok(Glyph.name(new Profile.Bind(Codes.A,Codes.LB), Profile.Glyphs.XBOX, Glyph.Family.UNKNOWN).equals("LB+A"), "combo label");
        ok(ModKeys.namespace("key.examplemod.open").equals("examplemod"), "mod namespace");
        ok(ModKeys.isVanilla("key.jump") && ModKeys.isVanilla("key.hotbar.3") && !ModKeys.isVanilla("key.create.toolbox"), "vanilla detection");
        ok(ModKeys.namespace("weird").equals("minecraft"), "non-key name treated as vanilla");
        java.util.Map<String,String> m = new java.util.HashMap<>(); m.put("Done","Hecho"); T.setMap(m);
        ok(T.tr("Done").equals("Hecho") && T.tr("Not translated").equals("Not translated"), "translation + English fallback");
        Profile pf = new Profile(); pf.modKeys.put("key.x.y", null); pf.modKeys.put("key.x.z", new Profile.ModKey()); pf.modKeys.get("key.x.z").bind = new Profile.Bind(99, 3); pf.sanitize();
        ok(pf.modKeys.size()==1 && pf.modKeys.get("key.x.z").bind.in==-1, "modkey sanitize");
        System.out.println(f==0?"extra ok":"extra FAILED "+f); System.exit(f==0?0:1);
    }
}
