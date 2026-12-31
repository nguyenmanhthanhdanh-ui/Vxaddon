package com.vxaddon.addon.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_2487;
import net.minecraft.class_2591;
import net.minecraft.class_2680;
import net.minecraft.class_5321;

public class SusChunkFinder extends Module {
   private static final int lillIIliil;
   private static final int IiI1li1IIl;
   private static final Predicate<class_2680> IlIIiiliI1iI;
   private final SettingGroup IIiIliiIlil1ii;
   private final SettingGroup III1i1Ii11il;
   private final Setting<Integer> IIi1l1i1i;
   private final Setting<Boolean> ili1iIlIlii1I;
   private final Setting<ShapeMode> IIlIIiiII;
   private final Setting<Integer> iiI1illiii;
   private final Setting<Boolean> l1l1lIIlii1;
   private final Setting<Boolean> IIII1IIIiiIiI;
   private final Setting<Boolean> Il1IIl1II;
   private final Setting<Boolean> illiIiiIII11;
   private final Setting<Boolean> IIli1111iiiiii;
   private final Setting<Boolean> Ii1l1l11II;
   private final Setting<Boolean> llIl11ilI1llII;
   private final Setting<Boolean> lllII1lI1i;
   private final Setting<Boolean> IiliII1IIIl1;
   private final Setting<SettingColor> l1IIli1Ii;
   private final Setting<SettingColor> illiiIi1111I;
   private final Setting<SettingColor> IlIi1iII1iiI;
   private final Setting<SettingColor> liil1i1l1;
   private final Setting<SettingColor> IIiiiIi1i;
   private final Setting<SettingColor> iII1Ill1lI;
   private final Setting<SettingColor> ll1lII1lili;
   private final Setting<SettingColor> IIillllIIiiIlI;
   private final Map<class_5321<class_1937>, Long2ObjectOpenHashMap<lII1lIl11>> liiIlilIlIlIi;
   private final Queue<Long> IlIliiliII;
   private final Set<Long> lil1iiIiIillIi;
   private final Queue<iIIiilllIllI> l1i1lI1i1;
   private final Queue<Long> llIIiIl1I1;
   private final Long2ObjectOpenHashMap<class_238> l1li11i111Il;
   private final Long2ObjectOpenHashMap<int[]> iIiilIIiIl1i;
   private final Map<Long, Integer> I11Ii1liIll;
   private volatile int IiI1I1il1IiI;
   private class_5321<class_1937> liI1IlillIl;
   private final Color I1llI11l1l1liI;
   private final Color I1l11l1liii1;
   private final Color IIii1I1i1il;
   private volatile boolean i1Ii1IIIIIiiIl;
   private class_5321<class_1937> iiIillIi11I;
   private Object IiIli1l1i11lli;
   private static final String[] Ilill1lIlI;
   private static final String[] I1IiiiiI1i;
   private static final long[] IlIiI1llliI;
   private static final Integer[] liIIIillIIl1I1;
   private static final long I1IlII1l1lIilI;
   private static final int IIII1iIllI;
   private static final long I1i111iillil1;
   // $FF: synthetic field
   private static int illiIi1IIIIi1l;

   public SusChunkFinder() {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var1 = (int)System.nanoTime();
            var1 *= var1;
            var1 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      Category var10001 = VxAddon.CATEGORY;
      String var10002 = (1253144564 ^ IIII1iIllI).Ilil1iiliI1I<invokedynamic>(1253144564 ^ IIII1iIllI, -1253131524 ^ IIII1iIllI);
      int var10003 = 1253144547 ^ IIII1iIllI;
      super(var10001, var10002, var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253122177 ^ IIII1iIllI));
      this.IIiIliiIlil1ii = this.settings.getDefaultGroup();
      int var25 = 1253144552 ^ IIII1iIllI;
      this.III1i1Ii11il = this.settings.createGroup(var25.Ilil1iiliI1I<invokedynamic>(var25, -1253138438 ^ IIII1iIllI));
      SettingGroup var4 = this.IIiIliiIlil1ii;
      IntSetting.Builder var26 = new IntSetting.Builder();
      var10003 = 1253144551 ^ IIII1iIllI;
      var26 = (IntSetting.Builder)var26.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253125940 ^ IIII1iIllI));
      var10003 = 1253144555 ^ IIII1iIllI;
      var26 = (IntSetting.Builder)var26.description(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253121779 ^ IIII1iIllI));
      var10003 = -1253116857 ^ IIII1iIllI;
      var26 = ((IntSetting.Builder)var26.defaultValue(var10003.Ii1Ii1Iiil<invokedynamic>(var10003, -1652860051330497662L ^ I1i111iillil1))).min(-1253139057 ^ IIII1iIllI);
      var10003 = -1253124424 ^ IIII1iIllI;
      var26 = var26.max(var10003.Ii1Ii1Iiil<invokedynamic>(var10003, -805649402345053828L ^ I1i111iillil1));
      var10003 = -1253138999 ^ IIII1iIllI;
      this.IIi1l1i1i = var4.add(var26.sliderMax(var10003.Ii1Ii1Iiil<invokedynamic>(var10003, -1616606160648705518L ^ I1i111iillil1)).build());
      var4 = this.IIiIliiIlil1ii;
      BoolSetting.Builder var31 = new BoolSetting.Builder();
      var10003 = 1253144574 ^ IIII1iIllI;
      var31 = (BoolSetting.Builder)var31.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253140417 ^ IIII1iIllI));
      var10003 = 1253144569 ^ IIII1iIllI;
      this.ili1iIlIlii1I = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)var31.description(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253119648 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139057 ^ IIII1iIllI)))).build());
      var4 = this.IIiIliiIlil1ii;
      EnumSetting.Builder var33 = new EnumSetting.Builder();
      var10003 = 1253144545 ^ IIII1iIllI;
      this.IIlIIiiII = var4.add(((EnumSetting.Builder)((EnumSetting.Builder)var33.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253122046 ^ IIII1iIllI))).defaultValue(ShapeMode.Both)).build());
      var4 = this.IIiIliiIlil1ii;
      IntSetting.Builder var34 = new IntSetting.Builder();
      var10003 = 1253144568 ^ IIII1iIllI;
      var34 = (IntSetting.Builder)var34.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253133698 ^ IIII1iIllI));
      var10003 = 1253144554 ^ IIII1iIllI;
      var34 = ((IntSetting.Builder)((IntSetting.Builder)var34.description(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253131256 ^ IIII1iIllI))).defaultValue(-1253139059 ^ IIII1iIllI)).min(-1253139058 ^ IIII1iIllI);
      var10003 = -1253123444 ^ IIII1iIllI;
      var34 = var34.max(var10003.Ii1Ii1Iiil<invokedynamic>(var10003, -5850784474288280252L ^ I1i111iillil1));
      var10003 = -1253139058 ^ IIII1iIllI;
      int var10004 = -1253133680 ^ IIII1iIllI;
      this.iiI1illiii = var4.add(var34.sliderRange(var10003, var10004.Ii1Ii1Iiil<invokedynamic>(var10004, -4263644291369712303L ^ I1i111iillil1)).build());
      var4 = this.IIiIliiIlil1ii;
      BoolSetting.Builder var38 = new BoolSetting.Builder();
      var10003 = 1253144558 ^ IIII1iIllI;
      var38 = (BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253142058 ^ IIII1iIllI));
      var10003 = 1253144550 ^ IIII1iIllI;
      this.l1l1lIIlii1 = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.description(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253140057 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::IlilIIlli)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144571 ^ IIII1iIllI;
      this.IIII1IIIiiIiI = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253136864 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::iiI1i1I11)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144570 ^ IIII1iIllI;
      this.Il1IIl1II = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253129223 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::Iii1iI11I)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144556 ^ IIII1iIllI;
      this.illiIiiIII11 = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253130587 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::llIlilII11Ili)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144559 ^ IIII1iIllI;
      this.IIli1111iiiiii = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253129754 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::IlIIlIi1IIl)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144567 ^ IIII1iIllI;
      this.Ii1l1l11II = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253142878 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139057 ^ IIII1iIllI)))).onChanged(this::I1iIIllil1ll)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144573 ^ IIII1iIllI;
      this.llIl11ilI1llII = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253140582 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::liliilill1)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144557 ^ IIII1iIllI;
      this.lllII1lI1i = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253134794 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139058 ^ IIII1iIllI)))).onChanged(this::Ilii1ii1Ii)).build());
      var4 = this.IIiIliiIlil1ii;
      var38 = new BoolSetting.Builder();
      var10003 = 1253144561 ^ IIII1iIllI;
      this.IiliII1IIIl1 = var4.add(((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)var38.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253118020 ^ IIII1iIllI))).defaultValue(Boolean.valueOf((boolean)(-1253139057 ^ IIII1iIllI)))).onChanged(this::l111l1I1ili1i1)).build());
      var4 = this.III1i1Ii11il;
      ColorSetting.Builder var48 = new ColorSetting.Builder();
      var10003 = 1253144566 ^ IIII1iIllI;
      this.l1IIli1Ii = var4.add(((ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253125362 ^ IIII1iIllI))).defaultValue(new SettingColor((-1253123008 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253123008 ^ IIII1iIllI, -193277444498805882L ^ I1i111iillil1), (-1253116486 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253116486 ^ IIII1iIllI, -1904309499400879504L ^ I1i111iillil1), -1253139057 ^ IIII1iIllI)).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144572 ^ IIII1iIllI;
      var48 = (ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253132806 ^ IIII1iIllI));
      int var10005 = (-1253135233 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253135233 ^ IIII1iIllI, -676436003553813578L ^ I1i111iillil1);
      int var10006 = -1253139057 ^ IIII1iIllI;
      int var10007 = -1253138999 ^ IIII1iIllI;
      this.illiiIi1111I = var4.add(var48.defaultValue(new SettingColor(var10005, var10006, var10007.Ii1Ii1Iiil<invokedynamic>(var10007, -1616606160648705518L ^ I1i111iillil1))).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144544 ^ IIII1iIllI;
      var48 = (ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253133221 ^ IIII1iIllI));
      var10005 = (-1253138027 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253138027 ^ IIII1iIllI, -5808756401642121637L ^ I1i111iillil1);
      var10006 = -1253139057 ^ IIII1iIllI;
      var10007 = -1253135323 ^ IIII1iIllI;
      this.IlIi1iII1iiI = var4.add(var48.defaultValue(new SettingColor(var10005, var10006, var10007.Ii1Ii1Iiil<invokedynamic>(var10007, -2735728314960389142L ^ I1i111iillil1))).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144575 ^ IIII1iIllI;
      var48 = (ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253135644 ^ IIII1iIllI));
      var10005 = (-1253128771 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253128771 ^ IIII1iIllI, -532077982588882310L ^ I1i111iillil1);
      var10006 = (-1253124217 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253124217 ^ IIII1iIllI, -2780068859551965093L ^ I1i111iillil1);
      var10007 = -1253134968 ^ IIII1iIllI;
      this.liil1i1l1 = var4.add(var48.defaultValue(new SettingColor(var10005, var10006, var10007.Ii1Ii1Iiil<invokedynamic>(var10007, -7927306652822840764L ^ I1i111iillil1))).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144549 ^ IIII1iIllI;
      var48 = (ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253138529 ^ IIII1iIllI));
      var10005 = (-1253128248 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253128248 ^ IIII1iIllI, -2356989758260203497L ^ I1i111iillil1);
      var10006 = (-1253128248 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253128248 ^ IIII1iIllI, -2356989758260203497L ^ I1i111iillil1);
      var10007 = -1253128248 ^ IIII1iIllI;
      this.IIiiiIi1i = var4.add(var48.defaultValue(new SettingColor(var10005, var10006, var10007.Ii1Ii1Iiil<invokedynamic>(var10007, -2356989758260203497L ^ I1i111iillil1))).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144546 ^ IIII1iIllI;
      var48 = (ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, 1253141324 ^ IIII1iIllI));
      var10005 = (-1253128248 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253128248 ^ IIII1iIllI, -2356989758260203497L ^ I1i111iillil1);
      var10006 = (-1253135311 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253135311 ^ IIII1iIllI, -7156099961250882577L ^ I1i111iillil1);
      var10007 = -1253122363 ^ IIII1iIllI;
      this.iII1Ill1lI = var4.add(var48.defaultValue(new SettingColor(var10005, var10006, var10007.Ii1Ii1Iiil<invokedynamic>(var10007, -9060303715524368107L ^ I1i111iillil1))).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144565 ^ IIII1iIllI;
      this.ll1lII1lili = var4.add(((ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253134611 ^ IIII1iIllI))).defaultValue(new SettingColor((-1253127601 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253127601 ^ IIII1iIllI, -9368819136610922L ^ I1i111iillil1), -1253139057 ^ IIII1iIllI, -1253139057 ^ IIII1iIllI)).build());
      var4 = this.III1i1Ii11il;
      var48 = new ColorSetting.Builder();
      var10003 = 1253144548 ^ IIII1iIllI;
      var48 = (ColorSetting.Builder)var48.name(var10003.Ilil1iiliI1I<invokedynamic>(var10003, -1253117501 ^ IIII1iIllI));
      var10005 = (-1253134367 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253134367 ^ IIII1iIllI, -6679395201182377950L ^ I1i111iillil1);
      var10006 = (-1253138125 ^ IIII1iIllI).Ii1Ii1Iiil<invokedynamic>(-1253138125 ^ IIII1iIllI, -1817952336634554626L ^ I1i111iillil1);
      var10007 = -1253138125 ^ IIII1iIllI;
      this.IIillllIIiiIlI = var4.add(var48.defaultValue(new SettingColor(var10005, var10006, var10007.Ii1Ii1Iiil<invokedynamic>(var10007, -1817952336634554626L ^ I1i111iillil1))).build());
      this.liiIlilIlIlIi = new HashMap();
      this.IlIliiliII = new ConcurrentLinkedQueue();
      this.lil1iiIiIillIi = ConcurrentHashMap.newKeySet();
      this.l1i1lI1i1 = new ConcurrentLinkedQueue();
      this.llIIiIl1I1 = new ConcurrentLinkedQueue();
      this.l1li11i111Il = new Long2ObjectOpenHashMap();
      this.iIiilIIiIl1i = new Long2ObjectOpenHashMap();
      this.I11Ii1liIll = new ConcurrentHashMap();
      this.I1llI11l1l1liI = new Color();
      this.I1l11l1liii1 = new Color();
      this.IIii1I1i1il = new Color();
   }

   public void onActivate() {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var1 = (int)System.nanoTime();
            var1 *= var1;
            var1 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.a();
      if (((int)System.nanoTime() | 1) == 0) {
         illiIi1IIIIi1l = illiIi1IIIIi1l;
         throw null;
      } else {
         this.IlIliiliII.clear();
         this.lil1iiIiIillIi.clear();
         this.iIiilIIiIl1i.clear();
         this.l1i1lI1i1.clear();
         this.llIIiIl1I1.clear();
         this.i1Ii1IIIIIiiIl = (boolean)(-1253139057 ^ IIII1iIllI);
         this.IiIli1l1i11lli = null;
         this.b();
      }
   }

   public void onDeactivate() {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var1 = (int)System.nanoTime();
            var1 *= var1;
            var1 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               if (((int)System.nanoTime() | 1) == 0) {
                  illiIi1IIIIi1l = illiIi1IIIIi1l;
                  throw null;
               }

               throw null;
            }
      }

      this.a();
      if (((int)System.nanoTime() | 1) == 0) {
         illiIi1IIIIi1l = illiIi1IIIIi1l;
         throw null;
      } else {
         this.IlIliiliII.clear();
         this.lil1iiIiIillIi.clear();
         this.iIiilIIiIl1i.clear();
         this.l1i1lI1i1.clear();
         this.llIIiIl1I1.clear();
      }
   }

   private Long2ObjectOpenHashMap<lII1lIl11> I1IiIi11ll11il() {
      // $FF: Couldn't be decompiled
   }

   private Long2ObjectOpenHashMap<lII1lIl11> ii11lIlii1l1Ii(class_5321<class_1937> var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            if (((int)System.nanoTime() | 1) == 0) {
               illiIi1IIIIi1l = illiIi1IIIIi1l;
               throw null;
            }

            int var2 = (int)System.nanoTime();
            var2 *= var2;
            if (((int)System.nanoTime() | 1) == 0) {
               illiIi1IIIIi1l = illiIi1IIIIi1l;
               throw null;
            }

            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      return (Long2ObjectOpenHashMap)this.liiIlilIlIlIi.computeIfAbsent(var1, SusChunkFinder::ll1lililiI);
   }

   private Long2ObjectOpenHashMap<lII1lIl11> II1lliiiii() {
      // $FF: Couldn't be decompiled
   }

   private void a() {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var1 = (int)System.nanoTime();
            var1 *= var1;
            var1 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.liiIlilIlIlIi.clear();
      this.l1li11i111Il.clear();
   }

   private void lI1lIl11l(class_2338 param1, lII1lIl11 param2) {
      // $FF: Couldn't be decompiled
   }

   private void lIIIillII(class_2338 var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var4 = (int)System.nanoTime();
            var4 *= var4;
            var4 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      long var2 = var1.method_10063();
      this.I1IiIi11ll11il().remove(var2);
      if (((int)System.nanoTime() | 1) == 0) {
         System.nanoTime();
         throw null;
      } else {
         this.l1li11i111Il.remove(var2);
      }
   }

   private void lillIlliIll11I(class_2338 param1) {
      // $FF: Couldn't be decompiled
   }

   private void Ii1ilI11i1lI(long param1) {
      // $FF: Couldn't be decompiled
   }

   private void I1IlIIllllllI(Long2ObjectOpenHashMap<lII1lIl11> param1, int param2, int param3) {
      // $FF: Couldn't be decompiled
   }

   private void b() {
      // $FF: Couldn't be decompiled
   }

   private void c() {
      // $FF: Couldn't be decompiled
   }

   private void IliIiill1III1i(long param1) {
      // $FF: Couldn't be decompiled
   }

   @EventHandler
   private void a(TickEvent.Post param1) {
      // $FF: Couldn't be decompiled
   }

   private int illil1iIlli(int param1, int param2, int param3, long param4) {
      // $FF: Couldn't be decompiled
   }

   @EventHandler
   private void a(ChunkDataEvent param1) {
      // $FF: Couldn't be decompiled
   }

   @EventHandler
   private void a(BlockUpdateEvent param1) {
      // $FF: Couldn't be decompiled
   }

   @EventHandler
   private void a(PacketEvent.Receive param1) {
      // $FF: Couldn't be decompiled
   }

   @EventHandler
   private void a(GameLeftEvent var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.a();
      this.IlIliiliII.clear();
      this.lil1iiIiIillIi.clear();
      this.iIiilIIiIl1i.clear();
      this.l1i1lI1i1.clear();
      this.llIIiIl1I1.clear();
      this.i1Ii1IIIIIiiIl = (boolean)(-1253139057 ^ IIII1iIllI);
      this.IiIli1l1i11lli = null;
   }

   @EventHandler
   private void a(Render3DEvent param1) {
      // $FF: Couldn't be decompiled
   }

   private boolean IIilliili1Ii(lII1lIl11 param1) {
      // $FF: Couldn't be decompiled
   }

   private SettingColor IiIIil111illI(lII1lIl11 param1) {
      // $FF: Couldn't be decompiled
   }

   private static lII1lIl11 ilIlIIlI1111Il(class_2680 param0) {
      // $FF: Couldn't be decompiled
   }

   private static lII1lIl11 iIilIiii1iiI1(class_2591<?> param0) {
      // $FF: Couldn't be decompiled
   }

   private static lII1lIl11 Ii1iIillil(class_2487 param0) {
      // $FF: Couldn't be decompiled
   }

   private void lliiIiili(class_2338 var1, class_2591 var2, class_2487 var3) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var8 = (int)System.nanoTime();
            var8 *= var8;
            var8 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      int var11 = lilIl1il1IIlIi.lI1111IiIiII;
      lII1lIl11 var5 = var2.iIilIiii1iiI1<invokedynamic>(var2);
      int var4 = var11;

      label39: {
         label38: {
            try {
               var12 = var5;
               if (var4 != 0) {
                  break label39;
               }

               if (var5 != null) {
                  break label38;
               }
            } catch (MatchException var7) {
               throw var7;
            }

            var5 = var3.Ii1iIillil<invokedynamic>(var3);
         }

         var12 = var5;
      }

      try {
         if (var12 != null) {
            this.l1i1lI1i1.add(new iIIiilllIllI(var1.method_10062(), var5));
            if (((int)System.nanoTime() | 1) == 0) {
               System.nanoTime();
               throw null;
            }
         }

      } catch (MatchException var6) {
         throw var6;
      }
   }

   private boolean II11li1l1Il(Map.Entry param1) {
      // $FF: Couldn't be decompiled
   }

   private static Long2ObjectOpenHashMap IliIlIlli11(class_5321 var0) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var1 = (int)System.nanoTime();
            var1 *= var1;
            var1 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               System.nanoTime();
               throw null;
            }

            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               if (((int)System.nanoTime() | 1) == 0) {
                  illiIi1IIIIi1l = illiIi1IIIIi1l;
                  throw null;
               }

               throw null;
            }
      }

      return new Long2ObjectOpenHashMap();
   }

   private static Long2ObjectOpenHashMap ll1lililiI(class_5321 var0) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var1 = (int)System.nanoTime();
            var1 *= var1;
            var1 = (int)System.nanoTime() & 1;
            if (((int)System.nanoTime() | 1) == 0) {
               illiIi1IIIIi1l = illiIi1IIIIi1l;
               throw null;
            }
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      return new Long2ObjectOpenHashMap();
   }

   private void l111l1I1ili1i1(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private void Ilii1ii1Ii(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               System.nanoTime();
               throw null;
            }

            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private void liliilill1(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            if (((int)System.nanoTime() | 1) == 0) {
               System.nanoTime();
               throw null;
            }
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private void I1iIIllil1ll(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               System.nanoTime();
               throw null;
            }

            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private void IlIIlIi1IIl(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
      if (((int)System.nanoTime() | 1) == 0) {
         System.nanoTime();
         throw null;
      }
   }

   private void llIlilII11Ili(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            if (((int)System.nanoTime() | 1) == 0) {
               illiIi1IIIIi1l = illiIi1IIIIi1l;
               throw null;
            }

            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private void Iii1iI11I(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      if (((int)System.nanoTime() | 1) == 0) {
         System.nanoTime();
         throw null;
      } else {
         this.b();
      }
   }

   private void iiI1i1I11(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private void IlilIIlli(Boolean var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               if (((int)System.nanoTime() | 1) == 0) {
                  System.nanoTime();
                  throw null;
               }

               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      this.b();
   }

   private static boolean l1IIliIIl1l(class_2680 var0) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var2 = (int)System.nanoTime();
            var2 *= var2;
            var2 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      int var5;
      try {
         if (var0.ilIlIIlI1111Il<invokedynamic>(var0) != null) {
            if (((int)System.nanoTime() | 1) == 0) {
               illiIi1IIIIi1l = illiIi1IIIIi1l;
               throw null;
            }

            var5 = -1253139058 ^ IIII1iIllI;
            return (boolean)var5;
         }
      } catch (MatchException var1) {
         throw var1;
      }

      var5 = -1253139057 ^ IIII1iIllI;
      return (boolean)var5;
   }

   static {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var20 = (int)System.nanoTime();
            var20 *= var20;
            var20 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      IIII1iIllI = -1253139057;
      I1i111iillil1 = -4266717490161641641L;
      String[] var15 = new String[29];
      int var13 = 0;
      String var12;
      int var14 = (var12 = IlIii11I1l<invokedynamic>()).length();
      char var11 = 17;
      int var19 = -1;

      label82:
      while(true) {
         ++var19;
         String var23 = var12.substring(var19, var19 + var11);
         int var10001 = -1;

         while(true) {
            char[] var40;
            label77: {
               char[] var27 = var23.toCharArray();
               int var10003 = var27.length;
               int var16 = 0;
               var40 = var27;
               int var30 = var10003;
               char[] var51;
               int var10004;
               if (var10003 <= 1) {
                  var51 = var27;
                  var10004 = var16;
               } else {
                  var40 = var27;
                  var30 = var10003;
                  if (var10003 <= var16) {
                     break label77;
                  }

                  var51 = var27;
                  var10004 = var16;
               }

               while(true) {
                  char var10005 = var51[var10004];
                  byte var10006;
                  switch (var16 % 7) {
                     case 0 -> var10006 = 92;
                     case 1 -> var10006 = 54;
                     case 2 -> var10006 = 67;
                     case 3 -> var10006 = 72;
                     case 4 -> var10006 = 69;
                     case 5 -> var10006 = 32;
                     default -> var10006 = 126;
                  }

                  var51[var10004] = (char)(var10005 ^ var10006);
                  ++var16;
                  if (var30 == 0) {
                     var10004 = var30;
                     var51 = var40;
                  } else {
                     if (var30 <= var16) {
                        break;
                     }

                     var51 = var40;
                     var10004 = var16;
                  }
               }
            }

            String var58 = (new String(var40)).intern();
            switch (var10001) {
               case 0:
                  var15[var13++] = var58;
                  if ((var19 += var11) >= var14) {
                     Ilill1lIlI = var15;
                     I1IiiiiI1i = new String[29];
                     long var2 = 4928399848524059457L;
                     long[] var8 = new long[26];
                     int var5 = 0;
                     String var6;
                     int var7 = (var6 = IlliiI1I11l<invokedynamic>()).length();
                     int var4 = 0;

                     label53:
                     while(true) {
                        var10001 = var4;
                        var4 += 8;
                        byte[] var9 = var6.substring(var10001, var4).getBytes(iiII11111Iil<invokedynamic>());
                        long[] var25 = var8;
                        var10001 = var5++;
                        long var45 = ((long)var9[0] & 255L) << 56 | ((long)var9[1] & 255L) << 48 | ((long)var9[2] & 255L) << 40 | ((long)var9[3] & 255L) << 32 | ((long)var9[4] & 255L) << 24 | ((long)var9[5] & 255L) << 16 | ((long)var9[6] & 255L) << 8 | (long)var9[7] & 255L;
                        byte var59 = -1;

                        while(true) {
                           long var62 = var45 ^ var2;
                           switch (var59) {
                              case 0:
                                 var25[var10001] = var62;
                                 if (var4 >= var7) {
                                    IlIiI1llliI = var8;
                                    liIIIillIIl1I1 = new Integer[26];
                                    IiI1li1IIl = true.Ii1Ii1Iiil<invokedynamic>(9603, 5724694498883360921L);
                                    lillIIliil = true.Ii1Ii1Iiil<invokedynamic>(20439, 8969143962426356439L);
                                    long var0 = 4041446098694982278L;
                                    var45 = 4041446098694637766L ^ var0;
                                    var10001 = -1;
                                    I1IlII1l1lIilI = var45;
                                    IlIIiiliI1iI = SusChunkFinder::l1IIliIIl1l;
                                    return;
                                 }
                                 break;
                              default:
                                 var25[var10001] = var62;
                                 if (var4 < var7) {
                                    continue label53;
                                 }

                                 var7 = (var6 = iIlil1l1IilIi<invokedynamic>()).length();
                                 var4 = 0;
                           }

                           var10001 = var4;
                           var4 += 8;
                           var9 = var6.substring(var10001, var4).getBytes(ll1IIiI1lIi1i<invokedynamic>());
                           var25 = var8;
                           var10001 = var5++;
                           var45 = ((long)var9[0] & 255L) << 56 | ((long)var9[1] & 255L) << 48 | ((long)var9[2] & 255L) << 40 | ((long)var9[3] & 255L) << 32 | ((long)var9[4] & 255L) << 24 | ((long)var9[5] & 255L) << 16 | ((long)var9[6] & 255L) << 8 | (long)var9[7] & 255L;
                           var59 = 0;
                        }
                     }
                  }

                  var11 = var12.charAt(var19);
                  break;
               default:
                  var15[var13++] = var58;
                  if ((var19 += var11) < var14) {
                     var11 = var12.charAt(var19);
                     continue label82;
                  }

                  var14 = (var12 = iii1llIilil<invokedynamic>()).length();
                  var11 = 11;
                  var19 = -1;
            }

            ++var19;
            var23 = var12.substring(var19, var19 + var11);
            var10001 = 0;
         }
      }
   }

   private static String Ilil1iiliI1I(int var0, int var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var9 = (int)System.nanoTime();
            var9 *= var9;
            var9 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      int var2 = (var0 ^ 1253144557 ^ IIII1iIllI) & (-1253154192 ^ IIII1iIllI);
      if (I1IiiiiI1i[var2] == null) {
         char[] var3 = Ilill1lIlI[var2].toCharArray();
         int var12;
         switch (var3[-1253139057 ^ IIII1iIllI] & (-1253139088 ^ IIII1iIllI)) {
            case 0:
               var12 = -1253139077 ^ IIII1iIllI;
               break;
            case 1:
               var12 = -1253139148 ^ IIII1iIllI;
               break;
            case 2:
               var12 = -1253139091 ^ IIII1iIllI;
               break;
            case 3:
               var12 = -1253139169 ^ IIII1iIllI;
               break;
            case 4:
               var12 = -1253139101 ^ IIII1iIllI;
               break;
            case 5:
               var12 = -1253139127 ^ IIII1iIllI;
               break;
            case 6:
               var12 = -1253138948 ^ IIII1iIllI;
               break;
            case 7:
               var12 = -1253138974 ^ IIII1iIllI;
               break;
            case 8:
               var12 = -1253138972 ^ IIII1iIllI;
               break;
            case 9:
               var12 = -1253139145 ^ IIII1iIllI;
               break;
            case 10:
               var12 = -1253139073 ^ IIII1iIllI;
               break;
            case 11:
               var12 = -1253138966 ^ IIII1iIllI;
               break;
            case 12:
               var12 = -1253139097 ^ IIII1iIllI;
               break;
            case 13:
               var12 = -1253138979 ^ IIII1iIllI;
               break;
            case 14:
               var12 = -1253139062 ^ IIII1iIllI;
               break;
            case 15:
               var12 = -1253138954 ^ IIII1iIllI;
               break;
            case 16:
               var12 = -1253138945 ^ IIII1iIllI;
               break;
            case 17:
               var12 = -1253139089 ^ IIII1iIllI;
               break;
            case 18:
               var12 = -1253139136 ^ IIII1iIllI;
               break;
            case 19:
               var12 = -1253139190 ^ IIII1iIllI;
               break;
            case 20:
               var12 = -1253139098 ^ IIII1iIllI;
               break;
            case 21:
               var12 = -1253138960 ^ IIII1iIllI;
               break;
            case 22:
               var12 = -1253138951 ^ IIII1iIllI;
               break;
            case 23:
               var12 = -1253139130 ^ IIII1iIllI;
               break;
            case 24:
               var12 = -1253139067 ^ IIII1iIllI;
               break;
            case 25:
               var12 = -1253138995 ^ IIII1iIllI;
               break;
            case 26:
               var12 = -1253138971 ^ IIII1iIllI;
               break;
            case 27:
               var12 = -1253139172 ^ IIII1iIllI;
               break;
            case 28:
               var12 = -1253139181 ^ IIII1iIllI;
               break;
            case 29:
               var12 = -1253139119 ^ IIII1iIllI;
               break;
            case 30:
               var12 = -1253139156 ^ IIII1iIllI;
               break;
            case 31:
               var12 = -1253139059 ^ IIII1iIllI;
               break;
            case 32:
               var12 = -1253139143 ^ IIII1iIllI;
               break;
            case 33:
               var12 = -1253139129 ^ IIII1iIllI;
               break;
            case 34:
               var12 = -1253139107 ^ IIII1iIllI;
               break;
            case 35:
               var12 = -1253139114 ^ IIII1iIllI;
               break;
            case 36:
               var12 = -1253139050 ^ IIII1iIllI;
               break;
            case 37:
               var12 = -1253138970 ^ IIII1iIllI;
               break;
            case 38:
               var12 = -1253139195 ^ IIII1iIllI;
               break;
            case 39:
               var12 = -1253139162 ^ IIII1iIllI;
               break;
            case 40:
               var12 = -1253139092 ^ IIII1iIllI;
               break;
            case 41:
               var12 = -1253139115 ^ IIII1iIllI;
               break;
            case 42:
               var12 = -1253138973 ^ IIII1iIllI;
               break;
            case 43:
               var12 = -1253139121 ^ IIII1iIllI;
               break;
            case 44:
               var12 = -1253139023 ^ IIII1iIllI;
               break;
            case 45:
               var12 = -1253139109 ^ IIII1iIllI;
               break;
            case 46:
               var12 = -1253139110 ^ IIII1iIllI;
               break;
            case 47:
               var12 = -1253139147 ^ IIII1iIllI;
               break;
            case 48:
               var12 = -1253139013 ^ IIII1iIllI;
               break;
            case 49:
               var12 = -1253139194 ^ IIII1iIllI;
               break;
            case 50:
               var12 = -1253139018 ^ IIII1iIllI;
               break;
            case 51:
               var12 = -1253138975 ^ IIII1iIllI;
               break;
            case 52:
               var12 = -1253139048 ^ IIII1iIllI;
               break;
            case 53:
               var12 = -1253139113 ^ IIII1iIllI;
               break;
            case 54:
               var12 = -1253139200 ^ IIII1iIllI;
               break;
            case 55:
               var12 = -1253139019 ^ IIII1iIllI;
               break;
            case 56:
               var12 = -1253139049 ^ IIII1iIllI;
               break;
            case 57:
               var12 = -1253139046 ^ IIII1iIllI;
               break;
            case 58:
               var12 = -1253139150 ^ IIII1iIllI;
               break;
            case 59:
               var12 = -1253139088 ^ IIII1iIllI;
               break;
            case 60:
               var12 = -1253139076 ^ IIII1iIllI;
               break;
            case 61:
               var12 = -1253138980 ^ IIII1iIllI;
               break;
            case 62:
               var12 = -1253139163 ^ IIII1iIllI;
               break;
            case 63:
               var12 = -1253139173 ^ IIII1iIllI;
               break;
            case 64:
               var12 = -1253139191 ^ IIII1iIllI;
               break;
            case 65:
               var12 = -1253139174 ^ IIII1iIllI;
               break;
            case 66:
               var12 = -1253138978 ^ IIII1iIllI;
               break;
            case 67:
               var12 = -1253138992 ^ IIII1iIllI;
               break;
            case 68:
               var12 = -1253138982 ^ IIII1iIllI;
               break;
            case 69:
               var12 = -1253139056 ^ IIII1iIllI;
               break;
            case 70:
               var12 = -1253139008 ^ IIII1iIllI;
               break;
            case 71:
               var12 = -1253139040 ^ IIII1iIllI;
               break;
            case 72:
               var12 = -1253139029 ^ IIII1iIllI;
               break;
            case 73:
               var12 = -1253139034 ^ IIII1iIllI;
               break;
            case 74:
               var12 = -1253139149 ^ IIII1iIllI;
               break;
            case 75:
               var12 = -1253138969 ^ IIII1iIllI;
               break;
            case 76:
               var12 = -1253139165 ^ IIII1iIllI;
               break;
            case 77:
               var12 = -1253139131 ^ IIII1iIllI;
               break;
            case 78:
               var12 = -1253139137 ^ IIII1iIllI;
               break;
            case 79:
               var12 = -1253139061 ^ IIII1iIllI;
               break;
            case 80:
               var12 = -1253139003 ^ IIII1iIllI;
               break;
            case 81:
               if (((int)System.nanoTime() | 1) == 0) {
                  System.nanoTime();
                  throw null;
               }

               var12 = -1253139036 ^ IIII1iIllI;
               break;
            case 82:
               var12 = -1253139070 ^ IIII1iIllI;
               break;
            case 83:
               var12 = -1253139081 ^ IIII1iIllI;
               break;
            case 84:
               var12 = -1253138997 ^ IIII1iIllI;
               break;
            case 85:
               var12 = -1253138967 ^ IIII1iIllI;
               break;
            case 86:
               var12 = -1253139030 ^ IIII1iIllI;
               break;
            case 87:
               var12 = -1253139052 ^ IIII1iIllI;
               break;
            case 88:
               var12 = -1253139112 ^ IIII1iIllI;
               break;
            case 89:
               var12 = -1253138988 ^ IIII1iIllI;
               break;
            case 90:
               var12 = -1253138993 ^ IIII1iIllI;
               break;
            case 91:
               var12 = -1253139028 ^ IIII1iIllI;
               break;
            case 92:
               var12 = -1253138984 ^ IIII1iIllI;
               break;
            case 93:
               var12 = -1253139141 ^ IIII1iIllI;
               break;
            case 94:
               var12 = -1253139151 ^ IIII1iIllI;
               break;
            case 95:
               var12 = -1253139025 ^ IIII1iIllI;
               break;
            case 96:
               var12 = -1253139116 ^ IIII1iIllI;
               break;
            case 97:
               var12 = -1253139158 ^ IIII1iIllI;
               break;
            case 98:
               var12 = -1253138989 ^ IIII1iIllI;
               break;
            case 99:
               var12 = -1253139111 ^ IIII1iIllI;
               break;
            case 100:
               var12 = -1253138999 ^ IIII1iIllI;
               break;
            case 101:
               var12 = -1253139002 ^ IIII1iIllI;
               break;
            case 102:
               var12 = -1253139192 ^ IIII1iIllI;
               break;
            case 103:
               var12 = -1253138955 ^ IIII1iIllI;
               break;
            case 104:
               var12 = -1253139167 ^ IIII1iIllI;
               break;
            case 105:
               var12 = -1253138990 ^ IIII1iIllI;
               break;
            case 106:
               var12 = -1253139085 ^ IIII1iIllI;
               break;
            case 107:
               var12 = -1253139170 ^ IIII1iIllI;
               break;
            case 108:
               var12 = -1253139176 ^ IIII1iIllI;
               break;
            case 109:
               var12 = -1253139139 ^ IIII1iIllI;
               break;
            case 110:
               var12 = -1253138958 ^ IIII1iIllI;
               break;
            case 111:
               var12 = -1253138953 ^ IIII1iIllI;
               break;
            case 112:
               var12 = -1253139187 ^ IIII1iIllI;
               break;
            case 113:
               var12 = -1253138952 ^ IIII1iIllI;
               break;
            case 114:
               var12 = -1253139004 ^ IIII1iIllI;
               break;
            case 115:
               var12 = -1253139126 ^ IIII1iIllI;
               break;
            case 116:
               var12 = -1253139168 ^ IIII1iIllI;
               break;
            case 117:
               var12 = -1253139140 ^ IIII1iIllI;
               break;
            case 118:
               var12 = -1253139054 ^ IIII1iIllI;
               break;
            case 119:
               var12 = -1253139183 ^ IIII1iIllI;
               break;
            case 120:
               var12 = -1253139184 ^ IIII1iIllI;
               break;
            case 121:
               var12 = -1253139080 ^ IIII1iIllI;
               break;
            case 122:
               var12 = -1253139134 ^ IIII1iIllI;
               break;
            case 123:
               var12 = -1253138994 ^ IIII1iIllI;
               break;
            case 124:
               var12 = -1253139084 ^ IIII1iIllI;
               break;
            case 125:
               var12 = -1253139032 ^ IIII1iIllI;
               break;
            case 126:
               var12 = -1253138964 ^ IIII1iIllI;
               break;
            case 127:
               var12 = -1253138996 ^ IIII1iIllI;
               break;
            case 128:
               var12 = -1253139146 ^ IIII1iIllI;
               break;
            case 129:
               var12 = -1253138977 ^ IIII1iIllI;
               break;
            case 130:
               var12 = -1253138963 ^ IIII1iIllI;
               break;
            case 131:
               var12 = -1253139186 ^ IIII1iIllI;
               break;
            case 132:
               var12 = -1253139011 ^ IIII1iIllI;
               break;
            case 133:
               var12 = -1253139039 ^ IIII1iIllI;
               break;
            case 134:
               var12 = -1253139125 ^ IIII1iIllI;
               break;
            case 135:
               var12 = -1253139138 ^ IIII1iIllI;
               break;
            case 136:
               var12 = -1253139193 ^ IIII1iIllI;
               break;
            case 137:
               var12 = -1253139099 ^ IIII1iIllI;
               break;
            case 138:
               var12 = -1253138956 ^ IIII1iIllI;
               break;
            case 139:
               var12 = -1253138983 ^ IIII1iIllI;
               break;
            case 140:
               var12 = -1253139012 ^ IIII1iIllI;
               break;
            case 141:
               var12 = -1253139060 ^ IIII1iIllI;
               break;
            case 142:
               var12 = -1253138950 ^ IIII1iIllI;
               break;
            case 143:
               var12 = -1253139031 ^ IIII1iIllI;
               break;
            case 144:
               var12 = -1253138986 ^ IIII1iIllI;
               break;
            case 145:
               var12 = -1253139069 ^ IIII1iIllI;
               break;
            case 146:
               var12 = -1253138965 ^ IIII1iIllI;
               break;
            case 147:
               var12 = -1253139015 ^ IIII1iIllI;
               break;
            case 148:
               var12 = -1253138976 ^ IIII1iIllI;
               break;
            case 149:
               var12 = -1253139103 ^ IIII1iIllI;
               break;
            case 150:
               var12 = -1253139124 ^ IIII1iIllI;
               break;
            case 151:
               var12 = -1253139144 ^ IIII1iIllI;
               break;
            case 152:
               var12 = -1253139006 ^ IIII1iIllI;
               break;
            case 153:
               var12 = -1253139199 ^ IIII1iIllI;
               break;
            case 154:
               var12 = -1253139123 ^ IIII1iIllI;
               break;
            case 155:
               var12 = -1253139160 ^ IIII1iIllI;
               break;
            case 156:
               var12 = -1253138961 ^ IIII1iIllI;
               break;
            case 157:
               var12 = -1253139166 ^ IIII1iIllI;
               break;
            case 158:
               var12 = -1253139058 ^ IIII1iIllI;
               break;
            case 159:
               var12 = -1253139047 ^ IIII1iIllI;
               break;
            case 160:
               var12 = -1253139020 ^ IIII1iIllI;
               break;
            case 161:
               var12 = -1253139055 ^ IIII1iIllI;
               break;
            case 162:
               var12 = -1253139155 ^ IIII1iIllI;
               break;
            case 163:
               var12 = -1253138959 ^ IIII1iIllI;
               break;
            case 164:
               var12 = -1253139100 ^ IIII1iIllI;
               break;
            case 165:
               var12 = -1253139007 ^ IIII1iIllI;
               break;
            case 166:
               var12 = -1253139090 ^ IIII1iIllI;
               break;
            case 167:
               var12 = -1253139135 ^ IIII1iIllI;
               break;
            case 168:
               var12 = -1253138949 ^ IIII1iIllI;
               break;
            case 169:
               var12 = -1253139064 ^ IIII1iIllI;
               break;
            case 170:
               var12 = -1253139185 ^ IIII1iIllI;
               break;
            case 171:
               var12 = -1253139120 ^ IIII1iIllI;
               break;
            case 172:
               var12 = -1253139128 ^ IIII1iIllI;
               break;
            case 173:
               var12 = -1253139133 ^ IIII1iIllI;
               break;
            case 174:
               var12 = -1253139196 ^ IIII1iIllI;
               break;
            case 175:
               var12 = -1253139178 ^ IIII1iIllI;
               break;
            case 176:
               var12 = -1253139108 ^ IIII1iIllI;
               break;
            case 177:
               var12 = -1253139016 ^ IIII1iIllI;
               break;
            case 178:
               var12 = -1253139142 ^ IIII1iIllI;
               break;
            case 179:
               var12 = -1253139014 ^ IIII1iIllI;
               break;
            case 180:
               var12 = -1253138957 ^ IIII1iIllI;
               break;
            case 181:
               var12 = -1253139096 ^ IIII1iIllI;
               break;
            case 182:
               var12 = -1253139043 ^ IIII1iIllI;
               break;
            case 183:
               var12 = -1253139117 ^ IIII1iIllI;
               break;
            case 184:
               var12 = -1253139057 ^ IIII1iIllI;
               break;
            case 185:
               var12 = -1253139180 ^ IIII1iIllI;
               break;
            case 186:
               var12 = -1253138991 ^ IIII1iIllI;
               break;
            case 187:
               var12 = -1253139066 ^ IIII1iIllI;
               break;
            case 188:
               var12 = -1253139035 ^ IIII1iIllI;
               break;
            case 189:
               var12 = -1253139153 ^ IIII1iIllI;
               break;
            case 190:
               var12 = -1253139154 ^ IIII1iIllI;
               break;
            case 191:
               var12 = -1253139175 ^ IIII1iIllI;
               break;
            case 192:
               var12 = -1253139045 ^ IIII1iIllI;
               break;
            case 193:
               var12 = -1253138962 ^ IIII1iIllI;
               break;
            case 194:
               var12 = -1253139132 ^ IIII1iIllI;
               break;
            case 195:
               var12 = -1253139065 ^ IIII1iIllI;
               break;
            case 196:
               var12 = -1253139189 ^ IIII1iIllI;
               break;
            case 197:
               var12 = -1253139033 ^ IIII1iIllI;
               break;
            case 198:
               var12 = -1253139068 ^ IIII1iIllI;
               break;
            case 199:
               var12 = -1253139017 ^ IIII1iIllI;
               break;
            case 200:
               var12 = -1253138946 ^ IIII1iIllI;
               break;
            case 201:
               var12 = -1253139042 ^ IIII1iIllI;
               break;
            case 202:
               var12 = -1253139105 ^ IIII1iIllI;
               break;
            case 203:
               var12 = -1253139075 ^ IIII1iIllI;
               break;
            case 204:
               var12 = -1253139078 ^ IIII1iIllI;
               break;
            case 205:
               var12 = -1253139009 ^ IIII1iIllI;
               break;
            case 206:
               var12 = -1253139022 ^ IIII1iIllI;
               break;
            case 207:
               var12 = -1253138987 ^ IIII1iIllI;
               break;
            case 208:
               var12 = -1253139041 ^ IIII1iIllI;
               break;
            case 209:
               var12 = -1253139000 ^ IIII1iIllI;
               break;
            case 210:
               var12 = -1253139072 ^ IIII1iIllI;
               break;
            case 211:
               var12 = -1253139159 ^ IIII1iIllI;
               break;
            case 212:
               var12 = -1253138968 ^ IIII1iIllI;
               break;
            case 213:
               var12 = -1253139082 ^ IIII1iIllI;
               break;
            case 214:
               var12 = -1253139026 ^ IIII1iIllI;
               break;
            case 215:
               var12 = -1253139177 ^ IIII1iIllI;
               break;
            case 216:
               var12 = -1253139051 ^ IIII1iIllI;
               break;
            case 217:
               var12 = -1253139157 ^ IIII1iIllI;
               break;
            case 218:
               var12 = -1253139161 ^ IIII1iIllI;
               break;
            case 219:
               var12 = -1253139079 ^ IIII1iIllI;
               break;
            case 220:
               var12 = -1253139179 ^ IIII1iIllI;
               break;
            case 221:
               var12 = -1253139198 ^ IIII1iIllI;
               break;
            case 222:
               var12 = -1253139164 ^ IIII1iIllI;
               break;
            case 223:
               var12 = -1253139094 ^ IIII1iIllI;
               break;
            case 224:
               var12 = -1253139074 ^ IIII1iIllI;
               break;
            case 225:
               var12 = -1253139005 ^ IIII1iIllI;
               break;
            case 226:
               var12 = -1253139071 ^ IIII1iIllI;
               break;
            case 227:
               var12 = -1253138998 ^ IIII1iIllI;
               break;
            case 228:
               var12 = -1253139044 ^ IIII1iIllI;
               break;
            case 229:
               var12 = -1253139106 ^ IIII1iIllI;
               break;
            case 230:
               var12 = -1253138985 ^ IIII1iIllI;
               break;
            case 231:
               var12 = -1253139118 ^ IIII1iIllI;
               break;
            case 232:
               var12 = -1253139038 ^ IIII1iIllI;
               break;
            case 233:
               var12 = -1253139053 ^ IIII1iIllI;
               break;
            case 234:
               var12 = -1253139171 ^ IIII1iIllI;
               break;
            case 235:
               var12 = -1253139095 ^ IIII1iIllI;
               break;
            case 236:
               var12 = -1253139197 ^ IIII1iIllI;
               break;
            case 237:
               var12 = -1253139188 ^ IIII1iIllI;
               break;
            case 238:
               var12 = -1253138981 ^ IIII1iIllI;
               break;
            case 239:
               var12 = -1253139083 ^ IIII1iIllI;
               break;
            case 240:
               var12 = -1253139010 ^ IIII1iIllI;
               break;
            case 241:
               var12 = -1253139021 ^ IIII1iIllI;
               break;
            case 242:
               var12 = -1253139024 ^ IIII1iIllI;
               break;
            case 243:
               var12 = -1253139122 ^ IIII1iIllI;
               break;
            case 244:
               var12 = -1253139086 ^ IIII1iIllI;
               break;
            case 245:
               var12 = -1253139001 ^ IIII1iIllI;
               break;
            case 246:
               var12 = -1253139182 ^ IIII1iIllI;
               break;
            case 247:
               var12 = -1253139104 ^ IIII1iIllI;
               break;
            case 248:
               var12 = -1253139152 ^ IIII1iIllI;
               break;
            case 249:
               var12 = -1253139087 ^ IIII1iIllI;
               break;
            case 250:
               var12 = -1253139063 ^ IIII1iIllI;
               break;
            case 251:
               var12 = -1253139102 ^ IIII1iIllI;
               break;
            case 252:
               var12 = -1253139037 ^ IIII1iIllI;
               break;
            case 253:
               var12 = -1253139027 ^ IIII1iIllI;
               break;
            case 254:
               var12 = -1253138947 ^ IIII1iIllI;
               break;
            default:
               var12 = -1253139093 ^ IIII1iIllI;
         }

         int var4 = var12;
         int var5 = (var1 & (-1253139088 ^ IIII1iIllI)) - var4;
         if (var5 < 0) {
            var5 += 256;
         }

         int var6 = ((var1 & (-1253154192 ^ IIII1iIllI)) >>> (-1253139065 ^ IIII1iIllI)) - var4;
         if (var6 < 0) {
            var6 += 256;
         }

         for(int var7 = -1253139057 ^ IIII1iIllI; var7 < var3.length; ++var7) {
            int var8 = var7 % (-1253139059 ^ IIII1iIllI);
            char var10002 = var3[var7];
            if (var8 == 0) {
               var3[var7] = (char)(var10002 ^ var5);
               var5 = ((var5 >>> (-1253139060 ^ IIII1iIllI) | var5 << (-1253139062 ^ IIII1iIllI)) ^ var3[var7]) & (-1253139088 ^ IIII1iIllI);
            } else {
               var3[var7] = (char)(var10002 ^ var6);
               var6 = ((var6 >>> (-1253139060 ^ IIII1iIllI) | var6 << (-1253139062 ^ IIII1iIllI)) ^ var3[var7]) & (-1253139088 ^ IIII1iIllI);
            }
         }

         I1IiiiiI1i[var2] = (new String(var3)).intern();
      }

      return I1IiiiiI1i[var2];
   }

   private static int Ii1Ii1Iiil(int var0, long var1) {
      switch ((int)System.nanoTime() & 1) {
         case 0:
         default:
            int var4 = (int)System.nanoTime();
            var4 *= var4;
            var4 = (int)System.nanoTime() & 1;
            break;
         case 1:
            if (((int)System.nanoTime() | 1) == 0) {
               Class var10000 = .I11IIll1Illi.class;
               throw null;
            }
      }

      int var3 = var0 ^ (int)(var1 & (-4266717490161620824L ^ I1i111iillil1)) ^ -1253121889 ^ IIII1iIllI;
      if (liIIIillIIl1I1[var3] == null) {
         if (((int)System.nanoTime() | 1) == 0) {
            System.nanoTime();
            throw null;
         }

         liIIIillIIl1I1[var3] = (int)(IlIiI1llliI[var3] ^ var1);
      }

      return liIIIillIIl1I1[var3];
   }

   // $FF: synthetic method
   private static void Iiii1I1iIIIl() {
      boolean var10000 = true;
      if (((int)System.nanoTime() | 1) == 0) {
         System.nanoTime();
         throw null;
      } else {
         System.nanoTime();
         if (((int)System.nanoTime() | 1) == 0) {
            System.nanoTime();
            throw null;
         }
      }
   }

   // $FF: synthetic method
   private static int Il11i1ll1l11l(int var0) {
      return var0 * var0;
   }

   // $FF: synthetic method
   private static int IIIlIi1li(int var0) {
      return var0 * var0;
   }
}
