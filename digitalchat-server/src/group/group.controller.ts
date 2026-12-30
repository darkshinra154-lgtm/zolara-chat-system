import {
  Body,
  Controller,
  Delete,
  Get,
  Param,
  Post,
  Put,
  Request,
  UseGuards,
} from '@nestjs/common';
import { GroupService } from './group.service';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser } from '../firebase/firestore-types';

@Controller('groups')
@UseGuards(AuthGuard)
export class GroupController {
  constructor(private readonly groupService: GroupService) {}

  @Get()
  list(@Request() req: { user: AuthenticatedUser }) {
    return this.groupService.listGroups(req.user.uid);
  }

  @Get(':groupId')
  getOne(
    @Param('groupId') groupId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.groupService.getGroup(groupId, req.user.uid);
  }

  @Post()
  create(
    @Request() req: { user: AuthenticatedUser },
    @Body()
    body: {
      name: string;
      description?: string;
      memberUids?: string[];
      qrJoinEnabled?: boolean;
    },
  ) {
    return this.groupService.createGroup(req.user.uid, body);
  }

  @Put(':groupId')
  update(
    @Param('groupId') groupId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body()
    body: {
      name?: string;
      description?: string;
      avatarUrl?: string;
      qrJoinEnabled?: boolean;
    },
  ) {
    return this.groupService.updateGroup(groupId, req.user.uid, body);
  }

  @Post(':groupId/members')
  addMembers(
    @Param('groupId') groupId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body('memberUids') memberUids: string[],
  ) {
    return this.groupService.addMembers(groupId, req.user.uid, memberUids);
  }

  @Post(':groupId/join-qr')
  joinQr(
    @Param('groupId') groupId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.groupService.joinViaQr(groupId, req.user.uid);
  }

  @Post(':groupId/leave')
  leave(
    @Param('groupId') groupId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.groupService.leaveGroup(groupId, req.user.uid);
  }

  @Delete(':groupId')
  remove(
    @Param('groupId') groupId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.groupService.deleteGroup(groupId, req.user.uid);
  }
}
