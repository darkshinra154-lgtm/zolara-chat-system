import { Module } from '@nestjs/common';
import { FriendController } from './friend.controller';
import { FriendService } from './friend.service';
import { FriendGateway } from './friend.gateway';

@Module({
  controllers: [FriendController],
  providers: [FriendService, FriendGateway],
  exports: [FriendService],
})
export class FriendModule {}
