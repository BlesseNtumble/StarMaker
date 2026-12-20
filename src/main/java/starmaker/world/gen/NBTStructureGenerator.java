package starmaker.world.gen;

import java.util.Random;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraftforge.fml.common.IWorldGenerator;
import starmaker.CoreConfig;
import starmaker.utils.MakerUtils;
import starmaker.utils.json.ParseFiles;

public class NBTStructureGenerator implements IWorldGenerator {

	private final NBTStructureConfiguration settings;

	public NBTStructureGenerator(NBTStructureConfiguration nbt_config) {
		this.settings = nbt_config;
	}


	@Override
	public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
		if(!(world instanceof WorldServer))
			return;

		WorldServer server_world = (WorldServer) world;

		if(this.settings.getAmountPerChunk() > 0) {
			for(int i = 0; i < this.settings.getAmountPerChunk(); i++) {
				generateStructureAt(this.settings.getStructureName(), server_world, random, chunkX, chunkZ);
			}
		} else if(this.settings.getGenChance() > 0 && this.settings.getGenChance() <= 100) {
			if(random.nextInt(100) <= this.settings.getGenChance()) {
				generateStructureAt(this.settings.getStructureName(), server_world, random, chunkX, chunkZ);
			}
		}

	}

	private void generateStructureAt(String name, WorldServer world, Random random, int chunkX, int chunkZ) {
		MinecraftServer server = world.getMinecraftServer();
		ResourceLocation loc = new ResourceLocation(CoreConfig.resourceDomain, name);
		Template template = MakerUtils.templates.get(server, loc);
		//template = world.getSaveHandler().getStructureTemplateManager().get(server, loc);
		if(template == null)
			return;

		// chunkX/chunkZ here are block coordinates of the chunk corner (from WE_ChunkProvider.populate).
		// Pick a column inside the chunk, apply the configured offset, then anchor to the surface of that column.
		BlockPos pos = new BlockPos(chunkX + random.nextInt(16), 1, chunkZ + random.nextInt(16));
		pos = pos.add(this.settings.getOffsetPos().getX(), 0, this.settings.getOffsetPos().getZ());
		pos = world.getTopSolidOrLiquidBlock(pos);
		pos = pos.add(0, this.settings.getOffsetPos().getY(), 0);
		PlacementSettings settings = new PlacementSettings();

		if(template != null) {
			BlockPos size = template.getSize();

			for(int x = 0; x < size.getX(); x++)
				for(int y = 0; y < size.getY(); y++)
					for(int z = 0; z < size.getZ(); z++) {

						if(y == 0 && this.settings.getIgnoreAir())
							continue; // Ground plane rests on terrain, skip obstruction check

						BlockPos checkPos = pos.add(Template.transformedBlockPos(settings, new BlockPos(x, y, z)));
						IBlockState checkState = world.getBlockState(checkPos);

							if(!checkState.getBlock().isAir(checkState, world, checkPos) && this.settings.getIgnoreAir())
								return; // Obstructed, can't generate here
					}

			BlockPos centerPos = pos.add(Template.transformedBlockPos(settings, new BlockPos(size.getX() / 2, 0, size.getZ() / 2)));
			int count_down = 1;
			while(world.isAirBlock(centerPos.down(count_down))) {
				centerPos = centerPos.down(count_down);
				count_down++;
			}
			pos = pos.down(count_down);

			if(this.settings.getBlockOnGen() != null) {
				IBlockState block = ParseFiles.getBlock(this.settings.getBlockOnGen());
				if(!(world.getBlockState(centerPos.down()).getBlock().equals(block.getBlock())))
					return;
			}

			//System.out.println(centerPos + " | " + pos + " | " + world.getBlockState(centerPos.down()));
			template.addBlocksToWorld(world, pos, settings);
		}
	}
}
