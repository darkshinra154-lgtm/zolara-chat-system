import {
  Body,
  Controller,
  Get,
  Param,
  Post,
  Request,
  UseGuards,
} from '@nestjs/common';
import { CallService } from './call.service';
import { InitiateCallDto } from './dto/call.dto';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser } from '../firebase/firestore-types';

@Controller('calls')
@UseGuards(AuthGuard)
export class CallController {
  constructor(private readonly callService: CallService) {}

  @Get('ice-servers')
  getIceServers() {
    return this.callService.getIceServers();
  }

  @Get('history')
  getHistory(@Request() req: { user: AuthenticatedUser }) {
    return this.callService.getCallHistory(req.user.uid);
  }

  @Post('initiate')
  initiate(
    @Request() req: { user: AuthenticatedUser },
    @Body() dto: InitiateCallDto,
  ) {
    return this.callService.initiateCall(req.user.uid, dto);
  }

  @Post(':callId/accept')
  accept(
    @Param('callId') callId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.callService.acceptCall(callId, req.user.uid);
  }

  @Post(':callId/reject')
  reject(
    @Param('callId') callId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.callService.rejectCall(callId, req.user.uid);
  }

  @Post(':callId/end')
  end(
    @Param('callId') callId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.callService.endCall(callId, req.user.uid);
  }
}
