import {
  Body,
  Controller,
  Delete,
  Get,
  Param,
  Post,
  Put,
  Query,
  Request,
  UseGuards,
} from '@nestjs/common';
import { FriendService } from './friend.service';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser, FriendshipStatus } from '../firebase/firestore-types';

@Controller('friends')
@UseGuards(AuthGuard)
export class FriendController {
  constructor(private readonly friendService: FriendService) {}

  @Get()
  list(
    @Request() req: { user: AuthenticatedUser },
    @Query('status') status?: FriendshipStatus,
  ) {
    return this.friendService.listFriendships(req.user.uid, status);
  }

  @Post('request')
  sendRequest(
    @Request() req: { user: AuthenticatedUser },
    @Body() body: { receiverId: string; introduce?: string },
  ) {
    return this.friendService.sendRequest(
      req.user.uid,
      body.receiverId,
      body.introduce,
    );
  }

  @Put(':friendshipId/respond')
  respond(
    @Param('friendshipId') friendshipId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body('status') status: FriendshipStatus,
  ) {
    return this.friendService.respondToRequest(friendshipId, req.user.uid, status);
  }

  @Delete(':friendshipId')
  remove(
    @Param('friendshipId') friendshipId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.friendService.removeFriendship(friendshipId, req.user.uid);
  }
}
