import { Body, Controller, Get, Param, Post, Request, UseGuards } from '@nestjs/common';
import { QrCodeService } from './qr-code.service';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser } from '../firebase/firestore-types';

@Controller('qr-code')
@UseGuards(AuthGuard)
export class QrCodeController {
  constructor(private readonly qrCodeService: QrCodeService) {}

  @Post('generate')
  generate(@Request() req: { user: AuthenticatedUser }) {
    return this.qrCodeService.generateQrToken(req.user.uid);
  }

  @Get(':token/status')
  status(@Param('token') token: string) {
    return this.qrCodeService.getQrStatus(token);
  }

  @Post(':token/confirm')
  confirm(
    @Param('token') token: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.qrCodeService.confirmQrScan(token, req.user.uid);
  }

  @Post('resolve')
  resolve(@Body('payload') payload: string) {
    return this.qrCodeService.resolveFriendPayload(payload);
  }
}
