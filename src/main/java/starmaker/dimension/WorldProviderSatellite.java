package starmaker.dimension;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Set;

import asmodeuscore.core.astronomy.sky.CustomCloudRender;
import micdoodle8.mods.galacticraft.api.GalacticraftRegistry;
import micdoodle8.mods.galacticraft.api.galaxies.CelestialBody;
import micdoodle8.mods.galacticraft.api.galaxies.GalaxyRegistry;
import micdoodle8.mods.galacticraft.api.galaxies.Satellite;
import micdoodle8.mods.galacticraft.api.vector.Vector3;
import micdoodle8.mods.galacticraft.api.world.IExitHeight;
import micdoodle8.mods.galacticraft.api.world.IOrbitDimension;
import micdoodle8.mods.galacticraft.api.world.ISolarLevel;
import micdoodle8.mods.galacticraft.api.world.IZeroGDimension;
import micdoodle8.mods.galacticraft.core.GalacticraftCore;
import micdoodle8.mods.galacticraft.core.client.CloudRenderer;
import micdoodle8.mods.galacticraft.core.dimension.SpaceStationWorldData;
import micdoodle8.mods.galacticraft.core.dimension.WorldProviderSpaceStation;
import micdoodle8.mods.galacticraft.core.util.WorldUtil;
import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import starmaker.dimension.sky.SkyProviderBody;
import starmaker.dimension.sky.WeatherProviderBody;
import starmaker.utils.MakerUtils;
import starmaker.utils.data.DimData;
import starmaker.world.BiomeProviderBody;

public class WorldProviderSatellite extends WorldProviderSpaceStation
		implements IOrbitDimension, IZeroGDimension, ISolarLevel, IExitHeight {

	Set<Entity> freefallingEntities = new HashSet<Entity>();

	protected DimData getDimData() {
		int id = -1;

		DimensionType type = DimensionManager.getProviderType(this.getDimension());

		for(Entry<String, Satellite> map : GalaxyRegistry.getRegisteredSatellites().entrySet()) {
			if(map.getValue().getDimensionIdStatic() == type.getId()) {
				id = map.getValue().getDimensionID();
				break;
			}
		}

		if (id == -1 || !MakerUtils.bodies.containsKey(id))
			return null;

		return MakerUtils.bodies.get(id);
	}

	@Override
	public CelestialBody getCelestialBody() {
		if (getDimData() != null) {
			return getDimData().getBody();
		}

		return GalacticraftCore.moonMoon;
	}

    @Override
    public Class<? extends IChunkGenerator> getChunkProviderClass()
    {
        return ChunkProviderSatellite.class;
    }
    
    @Override
    public Class<? extends BiomeProvider> getBiomeProviderClass()
    {
		return BiomeProviderBody.class;
    }

	@Override
	public DimensionType getDimensionType() {
		return DimensionManager.getProviderType(this.getDimension());
	}

	@Override
	public boolean hasSunset() {
		return false;
	}

	@Override
	public boolean isDaytime() {
		final float a = this.world.getCelestialAngle(0F);
		// TODO: adjust this according to size of planet below
		return a < 0.42F || a > 0.58F;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public Vector3 getFogColor() {
		DimData data = getDimData();
		if (data == null)
			return new Vector3(0, 0, 0);

		float f = 1.0F - this.getStarBrightness(1.0F);
		return new Vector3(data.getFogColor().x / 255.0F * f, data.getFogColor().y / 255.0F * f,
				data.getFogColor().z / 255.0F * f);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public Vector3 getSkyColor() {
		DimData data = getDimData();
		if (data == null)
			return new Vector3(0, 0, 0);

		float f = 1.0F - this.getStarBrightness(1.0F);
		return new Vector3(data.getSkyColor().x / 255.0F * f, data.getSkyColor().y / 255.0F * f,
				data.getSkyColor().z / 255.0F * f);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public float getStarBrightness(float par1) {
		DimData data = getDimData();
		float f = this.world.getCelestialAngle(par1);
		float f1 = 1.0F - (MathHelper.cos(f * ((float) Math.PI * 2F)) * 2.0F + 0.25F);
		f1 = MathHelper.clamp(f1, 0.0F, 1.0F);
		return f1 * f1 * 0.5F + (data != null ? data.getStarBrightness() : 0.0F);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public float getSunBrightness(float par1) {
		DimData data = getDimData();
		float f1 = this.world.getCelestialAngle(1.0F);
		float f2 = 1.0F - (MathHelper.cos(f1 * 3.1415927F * 2.0F) * 2.0F + 0.2F);
		f2 = MathHelper.clamp(f2, 0.0F, 1.0F);

		f2 = 1.0F - f2;

		return f2 * (data != null ? data.getSunBrightness() : 0.0F);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IRenderHandler getCloudRenderer() {
		DimData data = getDimData();

		if (data == null || data.getCloudColor() == null)
			return new CloudRenderer();

		if (super.getCloudRenderer() == null) {

			float[] f = { 1.0F };
			CustomCloudRender cloud = new CustomCloudRender(f) {

				@Override
				public ResourceLocation getCloudTexture() {
					return default_clouds;
				}

				@Override
				public Vec3d getCloudColor(float renderPartialTicks) {
					DimData d = getDimData();
					float f = this.mc.world.provider.getSunBrightness(1.0F);
					if (d == null || d.getCloudColor() == null)
						return new Vec3d(1, 1, 1);

					return new Vec3d(d.getCloudColor().x * f, d.getCloudColor().y * f,
							d.getCloudColor().z * f);
				}

				@Override
				public float getCloudMovementSpeed(WorldClient world) {
					return 1F;
				}
			};
			this.setCloudRenderer(cloud);
		}
		return super.getCloudRenderer();

	}

	@Override
	@SideOnly(Side.CLIENT)
	public float getCloudHeight() {
		DimData data = getDimData();
		return data != null && data.getCloudColor() != null ? data.getCloudHeight() : 0.0F;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IRenderHandler getWeatherRenderer() {
		DimData data = getDimData();
		return new WeatherProviderBody(data != null ? data : new DimData(GalacticraftCore.moonMoon));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IRenderHandler getSkyRenderer() {
		if (super.getSkyRenderer() == null) {
			DimData data = getDimData();
			this.setSkyRenderer(new SkyProviderBody(data != null ? data : new DimData(GalacticraftCore.moonMoon)));
		}

		return super.getSkyRenderer();
	}

	@Override
	public boolean canSpaceshipTierPass(int tier) {
		CelestialBody body = getCelestialBody();
		if (!(body instanceof Satellite))
			return false;
		return tier > ((Satellite) body).getParentPlanet().getTierRequirement();
	}

	@Override
	public ResourceLocation getDungeonChestType() {
		return null;
	}

	@Override
	public int getDungeonSpacing() {
		return 0;
	}

	@Override
	public float getFallDamageModifier() {
		DimData data = getDimData();
		return data != null ? data.getFallDamageModifier() : 0.0F;
	}

	@Override
	public double getFuelUsageMultiplier() {
		DimData data = getDimData();
		return data != null ? data.getFuelUsageModificator() : 1.0F;
	}

	@Override
	public float getGravity() {
		DimData data = getDimData();
		return data != null ? data.getGravity() : 0.0F;
	}

	@Override
	public List<Block> getSurfaceBlocks() {
		return null;
	}

	@Override
	public double getYCoordinateToTeleport() {
		return 1000;
	}

	@Override
	public double getSolarEnergyMultiplier() {
		return 0;
	}

	@Override
	public boolean inFreefall(Entity entity) {
		return freefallingEntities.contains(entity);
	}

	@Override
	public void setInFreefall(Entity entity) {
		freefallingEntities.add(entity);
	}

	@Override
	public void updateWeather() {
		freefallingEntities.clear();
		super.updateWeather();
	}

	@Override
	public String getPlanetToOrbit() {
		return "";
	}

	@Override
	public int getPlanetIdToOrbit() {
		CelestialBody body = getCelestialBody();
		if (!(body instanceof Satellite))
			return 0;
		return ((Satellite) body).getParentPlanet().getDimensionID();
	}

	@Override
	public int getYCoordToTeleportToPlanet() {
		return 5;
	}

	@Override
	public void createSkyProvider() {
        if (this.getCloudRenderer() == null)
            this.setCloudRenderer(super.getCloudRenderer());
	}

	@Override
	public float getSkyRotation() {
		return 0;
	}

	@Override
	public void setSpinDeltaPerTick(float arg0) {
	}

	@Override
	public long getDayLength() {
		DimData data = getDimData();
		return data != null ? data.getDayLenght() : 24000L;
	}
}
