import {
  Body,
  Controller,
  Get,
  Param,
  Post,
  Put,
  Request,
  UseGuards,
} from '@nestjs/common';
import { AuthService } from './auth.service';
import { AuthGuard } from './guards/auth.guard';
import { AdminGuard } from './guards/admin.guard';
import { AuthenticatedUser } from '../firebase/firestore-types';

@Controller('auth')
@UseGuards(AuthGuard)
export class AuthController {
  constructor(private readonly authService: AuthService) {}

  @Post('session')
  async syncSession(@Request() req: { user: AuthenticatedUser }) {
    return this.authService.syncSession(req.user);
  }

  @Get('me')
  async getMe(@Request() req: { user: AuthenticatedUser }) {
    return this.authService.getMe(req.user);
  }

  @Get('admin/verify')
  @UseGuards(AdminGuard)
  async verifyAdmin(@Request() req: { user: AuthenticatedUser }) {
    return this.authService.verifyAdmin(req.user);
  }

  @Put('basic-info')
  async updateBasicInfo(
    @Request() req: { user: AuthenticatedUser },
    @Body()
    body: {
      fullName?: string;
      bio?: string;
      statusMessage?: string;
      gender?: string;
      dateOfBirth?: string;
      profilePictureUrl?: string;
      coverImgUrl?: string;
      phoneNumber?: string;
      blockStrangers?: boolean;
    },
  ) {
    return this.authService.updateBasicInfo(req.user.uid, body);
  }

  @Post('logout')
  async logout(@Request() req: { user: AuthenticatedUser }) {
    return this.authService.revokeSession(req.user.uid);
  }

  @Get('profile/:userId')
  async getProfile(@Param('userId') userId: string) {
    return this.authService.getPublicProfile(userId);
  }
}
