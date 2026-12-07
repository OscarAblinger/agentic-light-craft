package dev.ablinger.lightcraft.radiance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The transport node conduit: a floating crystal that hosts links between network members.
 *
 * <p>It is deliberately not a full cube - neither the rendered crystal nor its collision box -
 * so it can sit visibly between blocks. It has no ticker; all of its state changes when it is
 * placed, broken or linked (see {@link TransportNodeBlockEntity}).
 */
public class TransportNodeBlock extends Block implements EntityBlock {

  /** The collision and selection shape of the crystal: a box covering the rendered crystal. */
  private static final VoxelShape SHAPE = Shapes.box(
      5.0 / 16.0, 3.0 / 16.0, 5.0 / 16.0,
      11.0 / 16.0, 13.0 / 16.0, 11.0 / 16.0);

  public TransportNodeBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new TransportNodeBlockEntity(pos, state);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }

  @Override
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
}
