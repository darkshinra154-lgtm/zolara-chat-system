import {
  Controller,
  Delete,
  Get,
  NotFoundException,
  Param,
  Post,
  Put,
  Query,
  Request,
  Body,
  UseGuards,
} from '@nestjs/common';
import { UserService } from './user.service';
import { SearchUserDto } from './dto/search-user.dto';
import { BlockUserDto, UnblockUserDto } from './dto/block-user.dto';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AdminGuard } from '../auth/guards/admin.guard';
import { AuthenticatedUser, UserRole } from '../firebase/firestore-types';

@Controller('users')
@UseGuards(AuthGuard)
export class UserController {
  constructor(private readonly userService: UserService) {}

  @Get()
  @UseGuards(AdminGuard)
  async getAllUsers(
    @Query('search') search?: string,
    @Query('page') page?: string,
    @Query('limit') limit?: string,
  ) {
    return this.userService.getAllUsers(search, Number(page), Number(limit));
  }

  @Get('blocked')
  @UseGuards(AdminGuard)
  async getBlockedUsers() {
    return this.userService.getBlockedUsers();
  }

  @Get(':id')
  async getUserById(
    @Param('id') id: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    const user = await this.userService.getUserById(
      id,
      req.user.uid,
      req.user.role === UserRole.ADMIN,
    );
    if (!user) {
      throw new NotFoundException('User not found');
    }
    return user;
  }

  @Get(':id/basic-info')
  async getUserBasicInfo(@Param('id') id: string) {
    const userInfo = await this.userService.getUserBasicInfo(id);
    if (!userInfo) {
      throw new NotFoundException('User info not found');
    }
    return userInfo;
  }

  @Post('search')
  async searchUser(@Body() searchUserDto: SearchUserDto) {
    return this.userService.searchUserByEmailOrPhone(
      searchUserDto.email,
      searchUserDto.phoneNumber,
    );
  }

  @Post('block')
  @UseGuards(AdminGuard)
  async blockUser(@Body() blockUserDto: BlockUserDto) {
    return this.userService.blockUser(
      blockUserDto.userId,
      blockUserDto.blockUntil,
    );
  }

  @Put('unblock')
  @UseGuards(AdminGuard)
  async unblockUser(@Body() unblockUserDto: UnblockUserDto) {
    return this.userService.unblockUser(unblockUserDto.userId);
  }

  @Delete(':id')
  @UseGuards(AdminGuard)
  async deleteUser(@Param('id') id: string) {
    return this.userService.deleteUser(id);
  }
}
