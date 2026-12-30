import {
  Body,
  Controller,
  Get,
  Param,
  Post,
  Put,
  Query,
  Request,
  UseGuards,
} from '@nestjs/common';
import { MessageService } from './message.service';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser, MediaType } from '../firebase/firestore-types';

@Controller('messages')
@UseGuards(AuthGuard)
export class MessageController {
  constructor(private readonly messageService: MessageService) {}

  @Get('conversations')
  listConversations(@Request() req: { user: AuthenticatedUser }) {
    return this.messageService.listConversations(req.user.uid);
  }

  @Post('conversations/direct')
  openDirect(
    @Request() req: { user: AuthenticatedUser },
    @Body('peerUserId') peerUserId: string,
  ) {
    return this.messageService.openDirectConversation(req.user.uid, peerUserId);
  }

  @Get('conversations/:conversationId')
  listMessages(
    @Param('conversationId') conversationId: string,
    @Request() req: { user: AuthenticatedUser },
    @Query('limit') limit?: string,
  ) {
    return this.messageService.listMessages(
      conversationId,
      req.user.uid,
      Number(limit),
    );
  }

  @Post('conversations/:conversationId')
  sendMessage(
    @Param('conversationId') conversationId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body()
    body: {
      text?: string;
      mediaType?: MediaType;
      mediaLabel?: string;
      replyToId?: string;
      replyToText?: string;
      forwarded?: boolean;
    },
  ) {
    return this.messageService.sendMessage(conversationId, req.user.uid, body);
  }

  @Put('conversations/:conversationId/:messageId/recall')
  recall(
    @Param('conversationId') conversationId: string,
    @Param('messageId') messageId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.messageService.recallMessage(
      conversationId,
      messageId,
      req.user.uid,
    );
  }

  @Put('conversations/:conversationId/:messageId/react')
  react(
    @Param('conversationId') conversationId: string,
    @Param('messageId') messageId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body('reaction') reaction: string,
  ) {
    return this.messageService.reactToMessage(
      conversationId,
      messageId,
      req.user.uid,
      reaction,
    );
  }

  @Put('conversations/:conversationId/typing')
  typing(
    @Param('conversationId') conversationId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body('isTyping') isTyping: boolean,
  ) {
    return this.messageService.setTyping(
      conversationId,
      req.user.uid,
      Boolean(isTyping),
    );
  }
}
