import { Module } from '@nestjs/common';
import { GroupController } from './group.controller';
import { GroupService } from './group.service';
import { GroupGateway } from './group.gateway';
import { StorageModule } from '../storage/storage.module';

@Module({
  imports: [StorageModule],
  controllers: [GroupController],
  providers: [GroupService, GroupGateway],
  exports: [GroupService],
})
export class GroupModule {}
